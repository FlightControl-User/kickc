package kickc.ic;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.function.Supplier;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

/**
 * Typed discovery for any machine. Each plug-in has its own class loader so
 * CPUs can share instruction implementations without coupling their versions.
 * Only open trusted JARs. Providers execute with the permissions of this JVM.
 */
public final class IcModules implements AutoCloseable {
   private static final class Installed {
      static final IcModules INSTANCE = installed();
   }

   private final ClassLoader classpath;
   private final List<Plugin> plugins = new ArrayList<>();

   /** Process-wide catalog. The caller must leave it open for the lifetime of RT. */
   public static IcModules discover() {
      return Installed.INSTANCE;
   }

   /** An independent catalog for an embedded machine. Close after its last machine stops. */
   public static IcModules load(Path... paths) {
      return new IcModules(null, List.of(paths));
   }

   private static IcModules installed() {
      ClassLoader parent = Thread.currentThread().getContextClassLoader();
      if(parent == null) parent = IcModules.class.getClassLoader();
      var locations = new ArrayList<Path>();
      String path = System.getProperty("kickc.ic.path", System.getProperty("kickc.runtime.cpu.path"));
      if(path != null) {
         if(!path.isBlank()) {
            for(String entry : path.split(File.pathSeparator, -1)) {
               if(entry.isBlank()) throw new ServiceConfigurationError("Empty entry in IC module path");
               locations.add(Path.of(entry));
            }
         }
      } else {
         var source = IcModules.class.getProtectionDomain().getCodeSource();
         if(source != null && "file".equals(source.getLocation().getProtocol())) {
            try {
               Path archive = Path.of(source.getLocation().toURI());
               Path directory = archive.resolveSibling("ic");
               if(Files.isRegularFile(archive) && Files.isDirectory(directory)) locations.add(directory);
            } catch(URISyntaxException ex) {
               throw new ServiceConfigurationError("Invalid IC module location", ex);
            }
         }
      }
      return new IcModules(parent, locations);
   }

   private IcModules(ClassLoader classpath, List<Path> paths) {
      this.classpath = classpath;
      try {
         var jars = new LinkedHashSet<Path>();
         for(Path path : paths) {
            if(Files.isDirectory(path)) {
               try(var entries = Files.list(path)) {
                  entries.filter(Files::isRegularFile)
                        .filter(file -> file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
                        .sorted().forEach(jars::add);
               }
            } else jars.add(path);
         }
         for(Path jar : jars) {
            try(var archive = new JarFile(jar.toFile())) {
               plugins.add(new Plugin(archive));
            }
         }
      } catch(IOException ex) {
         try { close(); } catch(IOException suppressed) { ex.addSuppressed(suppressed); }
         throw new ServiceConfigurationError("Cannot load IC modules from " + paths + ": " + ex.getMessage(), ex);
      }
   }

   /** CPU names can be listed before loading any code from an indexed plug-in. */
   public record CpuEntry(String id, List<String> aliases, Supplier<CpuModule> factory) {
      public CpuEntry(CpuModule module) {
         this(module.id(), module.aliases(), () -> module);
      }
   }

   /** Older JARs without a name index still advertise their names through the SPI. */
   public List<CpuEntry> cpus() {
      var entries = new ArrayList<CpuEntry>();
      if(classpath != null)
         ServiceLoader.load(CpuModule.class, classpath).forEach(module -> entries.add(new CpuEntry(module)));
      for(var plugin : plugins) {
         if(plugin.names.isEmpty()) {
            for(var module : plugin.providers(CpuModule.class)) entries.add(new CpuEntry(module));
         } else {
            var names = plugin.names;
            entries.add(new CpuEntry(names.getFirst(), names.subList(1, names.size()), plugin::cpu));
         }
      }
      return List.copyOf(entries);
   }

   private static final class Plugin {
      final URL url;
      final Set<String> services;
      final List<String> names;
      URLClassLoader loader;

      Plugin(JarFile jar) throws IOException {
         url = Path.of(jar.getName()).toUri().toURL();
         services = jar.stream().map(entry -> entry.getName())
               .filter(name -> name.startsWith("META-INF/services/")).collect(Collectors.toSet());
         var index = jar.getJarEntry("META-INF/kickc/cpu");
         if(index == null) names = List.of();
         else try(var stream = jar.getInputStream(index)) {
            names = List.of(new String(stream.readAllBytes(), StandardCharsets.UTF_8).strip().split("\\s+"));
         }
      }

      synchronized <T extends IcModule> List<T> providers(Class<T> type) {
         if(!services.contains("META-INF/services/" + type.getName())) return List.of();
         if(loader == null) loader = new URLClassLoader(new URL[]{url}, IcModules.class.getClassLoader());
         return ServiceLoader.load(type, loader).stream()
               .filter(provider -> provider.type().getClassLoader() == loader)
               .map(ServiceLoader.Provider::get).toList();
      }

      CpuModule cpu() {
         var cpus = providers(CpuModule.class);
         if(cpus.size() != 1 || !names.getFirst().equals(cpus.getFirst().id())
               || !names.subList(1, names.size()).equals(cpus.getFirst().aliases()))
            throw new ServiceConfigurationError("CPU index does not match provider in " + url);
         return cpus.getFirst();
      }
   }

   /** Discover only the requested type. A CPU-only machine need never initialize a video or sound chip. */
   public <T extends IcModule> List<T> providers(Class<T> type) {
      List<T> modules = new ArrayList<>();
      if(classpath != null) ServiceLoader.load(type, classpath).forEach(modules::add);
      for(var plugin : plugins) modules.addAll(plugin.providers(type));
      return List.copyOf(modules);
   }

   public <T extends IcModule> T require(Class<T> type, String id) {
      T result = null;
      for(T module : providers(type)) {
         if(!id.equalsIgnoreCase(module.id())) continue;
         if(result != null) throw new IllegalArgumentException("Duplicate IC module '" + id + "'");
         result = module;
      }
      if(result == null)
         throw new IllegalArgumentException("Missing IC module '" + id + "'. Install its JAR in ic/ or set -Dkickc.ic.path.");
      return result;
   }

   @Override public void close() throws IOException {
      IOException problem = null;
      for(var plugin : plugins) {
         if(plugin.loader == null) continue;
         try { plugin.loader.close(); }
         catch(IOException ex) {
            if(problem == null) problem = ex;
            else problem.addSuppressed(ex);
         }
      }
      if(problem != null) throw problem;
   }
}
