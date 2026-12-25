package kickc.test;

import kickc.CompileLog;
import kickc.model.Program;
import kickc.parser.CParser;
import kickc.parser.KickCParser;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.tree.Trees;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Count declarations before semantic analysis merges matching prototypes. */
class TestCbmHeaders {
   @ParameterizedTest
   // Target name, console implementation, KERNAL implementation (empty for non-CBM platforms).
   @CsvSource(textBlock = """
         rt                 , rt     , rt
         rtx                , rt     , rt
         c64                , c64    , c64
         c128               , c128   , c128
         vic20              , vic20  , vic20
         vic20_3k           , vic20  , vic20
         vic20_8k           , vic20  , vic20
         plus4              , plus4  , plus4
         c16                , plus4  , plus4
         cbm510             , cbm2   , cbm2
         cbm610             , cbm2   , cbm2
         cbm620             , cbm2   , cbm2
         cbm710             , cbm2   , cbm2
         cbm720             , cbm2   , cbm2
         mega65             , mega65 , mega65
         mega65_c64         , mega65 , c64
         mega65_remote      , mega65 , mega65
         mega65_c64_remote  , mega65 , c64
         cx16               , cx16   , cx16
         pet2001            , pet    , pet2001
         pet3008            , pet    , pet3032
         pet3016            , pet    , pet3032
         pet3032            , pet    , pet3032
         pet3032b           , pet    , pet3032
         pet4016            , pet    , pet4032
         pet4032            , pet    , pet4032
         pet4032b           , pet    , pet4032
         pet8032            , pet    , pet8032
         pet8096            , pet    , pet8032
         pet8296            , pet    , pet8032
         superpet           , pet    , pet8032
         nes                , nes    ,
         atarixl            , atarixl,
         """)
   void publicHeadersSelectOneApiPerTarget(String target, String console, String kernal) {
      String conio = "#include <conio.h>\n#include <conio-lines.h>\n";
      if(kernal == null) {
         checkApi(target, console, null, conio + conio);
         return;
      }
      String cbm = "#include <cbm.h>\n";
      String legacy = target.equals("cx16") ? "#include <cx16-conio.h>\n#include <cx16-kernal.h>\n" : "";
      checkApi(target, console, kernal, cbm + conio + cbm + conio + legacy);
      checkApi(target, console, kernal, legacy + conio + cbm + conio + cbm);
   }

   private static void checkApi(String target, String console, String kernal, String includes) {
      Program program = new Program();
      program.setLog(new CompileLog());
      program.addIncludePath("src/main/kc/include");
      program.addLibraryPath("src/main/kc/lib");
      var platform = CParser.loadPlatformFile(target, Path.of("."), List.of("src/main/kc/target"));
      program.setTargetPlatform(platform);
      CParser parser = new CParser(program);
      parser.setLastModifiedTimeStamp(Instant.MAX);
      var defines = platform.getDefines();
      assertEquals(target.equals("c16"), defines.containsKey("__C16__"));
      defines.forEach(parser::define);
      parser.addSourceLast(parser.makeLexer(CharStreams.fromString(includes)));

      Map<String, List<String>> prototypes = new HashMap<>();
      Map<String, List<String>> definitions = new HashMap<>();
      for(var decl : parser.getParser().file().declSeq().decl()) {
         boolean body = decl.declFunction() != null;
         if(!body && decl.declVariables() == null) continue;
         var declarator = body ? decl.declFunction().declarator() : decl.declVariables().declaratorInitList();
         // A pointer return type can wrap the procedure declarator, e.g. char* cbm_k_load(...).
         for(var node : Trees.findAllRuleNodes(declarator, KickCParser.RULE_declarator)) {
            if(node instanceof KickCParser.DeclaratorProcedureContext procedure &&
                  procedure.declarator() instanceof KickCParser.DeclaratorNameContext name) {
               String source = decl.getStart().getInputStream().getSourceName();
               (body ? definitions : prototypes).computeIfAbsent(name.getText(), k -> new ArrayList<>()).add(source);
            }
         }
      }
      var files = program.getLoadedFiles().stream().map(f -> Path.of(f).getFileName().toString()).toList();
      assertTrue(files.containsAll(List.of("conio-" + console + ".h", "conio-" + console + ".c")), files::toString);
      if(kernal != null)
         assertTrue(files.containsAll(List.of("cbm-" + kernal + ".h", "cbm-" + kernal + ".c")), files::toString);
      Api api = new Api(prototypes, definitions);
      boolean channelsOnly = defines.containsKey("__PET__") || defines.containsKey("__CBM2__");
      boolean rt = defines.containsKey("__RT__");
      boolean cx16 = defines.containsKey("__CX16__");
      boolean atari = defines.containsKey("__ATARIXL__");
      boolean cbm = kernal != null;
      boolean mega = defines.containsKey("__MEGA65__") && !defines.containsKey("__MEGA65_C64__");
      api.expect(true, "clrscr", "gotoxy", "wherex", "wherey", "screensize", "screensizex", "screensizey",
            "cputc", "cputln", "cputcxy", "cputs", "cputsxy", "textcolor", "bgcolor", "bordercolor",
            "kbhit", "cursor", "scroll");
      api.expect(channelsOnly, "getch");
      api.expect(true, "chline", "cvline", "cvlinexy");
      api.expect(atari, "revers", "clrkb");
      api.expect(cx16, "screenlayer0", "screenlayer1", "cpeekc", "cpeekcxy", "hscroll",
            "cx16_k_screen_get_mode", "cx16_k_screen_set_mode", "cx16_k_screen_set_charset",
            "cx16_k_screen_mode_is_40", "cx16_k_screen_mode_is_80", "cx16_k_screen_mode_get_x",
            "cx16_k_screen_mode_get_y", "cx16_k_macptr", "cx16_k_i2c_read_byte", "cx16_k_i2c_write_byte");
      api.expect(cbm, "cbm_k_chkin", "cbm_k_chkout", "cbm_k_clrchn", "cbm_k_clall", "cbm_k_chrin",
            "cbm_k_chrout", "cbm_k_getin", "cbm_k_screen", "cbm_k_stop");
      api.expect(cbm && !channelsOnly, "cbm_k_setlfs", "cbm_k_setnam", "cbm_k_open", "cbm_k_close", "cbm_k_readst",
            "cbm_k_setmsg", "cbm_k_load", "cbm_k_save", "cbm_k_plot_get", "cbm_k_plot_set",
            "cbm_k_rdtim", "cbm_k_settim");
      api.expect(cbm && !channelsOnly && !rt, "cbm_k_acptr", "cbm_k_ciout", "cbm_k_listen", "cbm_k_scnkey",
            "cbm_k_second", "cbm_k_talk", "cbm_k_tksa", "cbm_k_unlsn", "cbm_k_untlk");
      api.expect(cbm && !channelsOnly && !rt && !mega, "cbm_k_iobase");
      api.expect(cbm && !rt && !mega, "cbm_k_udtim");
      api.expect(mega, "cbm_k_scan_stop_key");
      api.expect(mega || defines.containsKey("__C128__"), "cbm_k_setbnk");
      api.expect(rt, "cbm_k_clrscr", "cbm_k_kbhit");
   }

   private record Api(Map<String, List<String>> prototypes, Map<String, List<String>> definitions) {
      void expect(boolean available, String... names) {
         for(String name : names) {
            var headers = prototypes.getOrDefault(name, List.of());
            var sources = definitions.getOrDefault(name, List.of());
            assertEquals(available ? 1 : 0, headers.size(), () -> name + " declarations in " + headers);
            assertEquals(available ? 1 : 0, sources.size(), () -> name + " implementations in " + sources);
         }
      }
   }
}
