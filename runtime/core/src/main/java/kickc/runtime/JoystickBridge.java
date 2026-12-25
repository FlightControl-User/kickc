package kickc.runtime;

import javax.swing.*;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.prefs.Preferences;

import static java.awt.event.KeyEvent.*;

/**
 * Two digital joystick sockets. The Swing thread owns routing and held keys.
 * The machine receives only changed masks, with one bit per closed switch.
 */
public final class JoystickBridge implements AutoCloseable {
   public static final int UP = 1, DOWN = 2, LEFT = 4, RIGHT = 8, FIRE = 16;

   public enum Source {
      NONE("None"), USB_1("USB joystick 1"), USB_2("USB joystick 2"),
      ARROWS("Arrows + Space"), LETTERS("WASD / ZQSD + F"), NUMPAD("Numpad 8/2/4/6 + 0");

      private final String label;
      Source(String label) { this.label = label; }
   }

   private record Binding(Source source, int mask) {}
   private final Map<Integer, Binding> held = new HashMap<>();
   private final BiConsumer<Integer, Integer> sink;
   private final Supplier<GamepadSource> devices;
   private final Source[] ports = {Source.USB_2, Source.USB_1};
   private final int[] output = new int[2];
   private final int[] usb = new int[2];
   private final String[] names = new String[2];
   private boolean focused, closed;
   private Thread poller;

   public JoystickBridge(BiConsumer<Integer, Integer> sink) {
      this(sink, GamepadSource::open);
      var prefs = Preferences.userNodeForPackage(JoystickBridge.class);
      for(int i = 0; i < ports.length; i++) {
         String name = prefs.get("joystickPort" + (i + 1), ports[i].name());
         for(var source : Source.values()) if(source.name().equals(name)) ports[i] = source;
      }
      if(ports[0] == ports[1]) ports[0] = Source.NONE;
   }

   JoystickBridge(BiConsumer<Integer, Integer> sink, Supplier<GamepadSource> devices) {
      this.sink = Objects.requireNonNull(sink);
      this.devices = devices;
   }

   public Source source(int port) { return ports[Objects.checkIndex(port - 1, 2)]; }

   /** Selecting an input already in use exchanges the two assignments. */
   public void setSource(int port, Source source) {
      int index = Objects.checkIndex(port - 1, 2);
      Objects.requireNonNull(source);
      if(source != Source.NONE && ports[1 - index] == source) ports[1 - index] = ports[index];
      ports[index] = source;
      held.values().removeIf(binding -> !assigned(binding.source));
      updatePolling();
      publish();
   }

   public void swap() {
      Source previous = ports[0];
      ports[0] = ports[1];
      ports[1] = previous;
      publish();
   }

   private boolean assigned(Source source) {
      return ports[0] == source || ports[1] == source;
   }

   private void save() {
      var prefs = Preferences.userNodeForPackage(JoystickBridge.class);
      for(int i = 0; i < ports.length; i++) prefs.put("joystickPort" + (i + 1), ports[i].name());
   }

   public JMenu menu() {
      JMenu menu = new JMenu("Joysticks");
      menu.addMenuListener(new MenuListener() {
         @Override public void menuSelected(MenuEvent event) { populate(menu); }
         @Override public void menuDeselected(MenuEvent event) {}
         @Override public void menuCanceled(MenuEvent event) {}
      });
      populate(menu);
      return menu;
   }

   private void populate(JMenu menu) {
      menu.removeAll();
      for(int port = 1; port <= 2; port++) {
         int socket = port;
         var choices = new JMenu("Port " + port + " · " + source(port).label);
         var group = new ButtonGroup();
         for(var source : Source.values()) {
            String name = switch(source) {
               case USB_1 -> names[0];
               case USB_2 -> names[1];
               default -> null;
            };
            String label = source.label;
            if(name != null && !name.equals(label)) label += " (" + name + ")";
            var item = new JRadioButtonMenuItem(label, source == source(port));
            item.addActionListener(e -> { setSource(socket, source); save(); });
            group.add(item);
            choices.add(item);
         }
         menu.add(choices);
      }
      menu.addSeparator();
      var swap = new JMenuItem("Swap ports");
      swap.addActionListener(event -> { swap(); save(); });
      menu.add(swap);
   }

   boolean press(KeyEvent event, KeyboardLayout layout) {
      if(closed || event.isControlDown() || event.isAltDown() || event.isAltGraphDown() || event.isMetaDown())
         return false;
      int key = hostKey(event);
      if(held.containsKey(key)) return true;
      for(Source source : ports) {
         int mask = keys(source, event, layout);
         if(mask != 0) {
            held.put(key, new Binding(source, mask));
            publish();
            return true;
         }
      }
      return false;
   }

   boolean release(KeyEvent event) {
      if(held.remove(hostKey(event)) == null) return false;
      publish();
      return true;
   }

   private static int hostKey(KeyEvent event) {
      return (event.getKeyCode() << 3) | event.getKeyLocation();
   }

   private static int keys(Source source, KeyEvent event, KeyboardLayout layout) {
      int code = event.getKeyCode();
      boolean pad = event.getKeyLocation() == KEY_LOCATION_NUMPAD;
      return switch(source) {
         case ARROWS -> pad ? 0 : switch(code) {
            case VK_UP -> UP;
            case VK_DOWN -> DOWN;
            case VK_LEFT -> LEFT;
            case VK_RIGHT -> RIGHT;
            case VK_SPACE -> FIRE;
            default -> 0;
         };
         case LETTERS -> switch(code) {
            case VK_W -> layout == KeyboardLayout.US ? UP : 0;
            case VK_A -> layout == KeyboardLayout.US ? LEFT : 0;
            case VK_Z -> layout == KeyboardLayout.BE ? UP : 0;
            case VK_Q -> layout == KeyboardLayout.BE ? LEFT : 0;
            case VK_S -> DOWN;
            case VK_D -> RIGHT;
            case VK_F -> FIRE;
            default -> 0;
         };
         case NUMPAD -> switch(code) {
            case VK_NUMPAD8, VK_KP_UP -> UP;
            case VK_NUMPAD2, VK_KP_DOWN -> DOWN;
            case VK_NUMPAD4, VK_KP_LEFT -> LEFT;
            case VK_NUMPAD6, VK_KP_RIGHT -> RIGHT;
            case VK_NUMPAD7 -> UP | LEFT;
            case VK_NUMPAD9 -> UP | RIGHT;
            case VK_NUMPAD1 -> DOWN | LEFT;
            case VK_NUMPAD3 -> DOWN | RIGHT;
            case VK_NUMPAD0 -> FIRE;
            case VK_INSERT -> pad ? FIRE : 0;
            default -> 0;
         };
         default -> 0;
      };
   }

   private void publish() {
      for(int i = 0; i < ports.length; i++) {
         int value = switch(ports[i]) {
            case USB_1 -> usb[0];
            case USB_2 -> usb[1];
            default -> 0;
         };
         for(Binding binding : held.values()) if(binding.source == ports[i]) value |= binding.mask;
         if(output[i] != value) {
            output[i] = value;
            sink.accept(i + 1, value);
         }
      }
   }

   void focusGained() {
      focused = true;
      updatePolling();
   }

   private void updatePolling() {
      boolean needed = focused && !closed && (assigned(Source.USB_1) || assigned(Source.USB_2));
      if(needed && poller == null) {
         poller = Thread.ofPlatform().daemon().name("RT joystick input").unstarted(this::poll);
         poller.start();
      } else if(!needed && poller != null) {
         poller.interrupt();
         poller = null;
         usb[0] = usb[1] = 0;
      }
   }

   private void poll() {
      Thread current = Thread.currentThread();
      try(GamepadSource source = devices.get()) {
         int previousA = -2, previousB = -2;
         while(!current.isInterrupted()) {
            int a = source.read(0), b = source.read(1);
            if(a != previousA || b != previousB) {
               String first = a < 0 ? "disconnected" : source.name(0);
               String second = b < 0 ? "disconnected" : source.name(1);
               SwingUtilities.invokeLater(() -> {
                  if(poller != current) return;
                  names[0] = first;
                  names[1] = second;
                  usb[0] = a < 0 ? 0 : a & 31;
                  usb[1] = b < 0 ? 0 : b & 31;
                  publish();
               });
               previousA = a;
               previousB = b;
            }
            Thread.sleep(a < 0 && b < 0 ? 300 : 12);
         }
      } catch(InterruptedException ignored) {
         current.interrupt();
      } catch(RuntimeException | LinkageError failure) {
         SwingUtilities.invokeLater(() -> {
            if(poller != current) return;
            names[0] = names[1] = "unavailable";
            usb[0] = usb[1] = 0;
            publish();
            System.err.println("USB joystick input unavailable: " + failure.getMessage());
         });
      }
   }

   void releaseKeys() {
      held.clear();
      publish();
   }

   /** Drop all input and stop polling when the display loses focus. */
   public void release() {
      focused = false;
      updatePolling();
      releaseKeys();
   }

   @Override public void close() {
      closed = true;
      release();
   }
}
