package kickc.debugger;

import kickc.ide.ui.Ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static kickc.ide.ui.Ui.*;

/** A list of alternative stop conditions, edited on the Swing event thread. */
public final class ConditionPanel extends JPanel {
   private final DefaultListModel<String> model = new DefaultListModel<>();
   private final JList<String> rules = new JList<>(model);
   private final JTextField input = field("Enter a condition and press Enter", 14);
   private BreakConditions current = new BreakConditions(List.of());

   public ConditionPanel(Consumer<String> error) {
      super(new BorderLayout());
      JPanel bar = new JPanel(new BorderLayout(6, 0));
      bar.setBorder(new EmptyBorder(5, 6, 5, 6));
      input.addActionListener(event -> {
         String text = input.getText().strip();
         try {
            var next = new ArrayList<>(current.expressions());
            if(!next.contains(text)) next.add(text);
            setConditions(new BreakConditions(next));
            rules.setSelectedValue(text, true);
            input.setText("");
         } catch(IllegalArgumentException ex) {
            error.accept(ex.getMessage());
            input.selectAll();
            input.requestFocusInWindow();
         }
      });
      bar.add(input);
      JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
      JButton add = button(Ui.action("+ Add", null, input::postActionEvent));
      add.putClientProperty("primary", true);
      tools.add(add);
      Action remove = Ui.action("Remove", null, () -> {
         var next = new ArrayList<>(current.expressions());
         next.removeAll(rules.getSelectedValuesList());
         setConditions(new BreakConditions(next));
      });
      tools.add(button(remove));
      bar.add(tools, BorderLayout.EAST);
      add(bar, BorderLayout.NORTH);

      onChange(rules, () -> {
         rules.setFont(MONO.deriveFont(MONO.getSize2D() - 1));
         rules.setFixedCellHeight(Math.max(25, rules.getFontMetrics(rules.getFont()).getHeight() + 6));
      });
      rules.setBackground(BG);
      rules.setForeground(MINT);
      rules.setBorder(new EmptyBorder(4, 8, 4, 8));
      rules.getInputMap().put(KeyStroke.getKeyStroke("DELETE"), "remove");
      rules.getActionMap().put("remove", remove);
      add(scroll(rules));
      JPanel examples = new JPanel(new GridLayout(0, 1, 0, 2));
      examples.setBorder(new EmptyBorder(6, 9, 7, 9));
      examples.add(label("Stop when any rule matches. Use && for AND and || for OR.", DIM));
      for(String example : List.of("call(main) && counter == 5", "changed($0400) || %X >= $F0")) {
         JLabel code = label(example, BLUE);
         onChange(code, () -> code.setFont(MONO.deriveFont(MONO.getSize2D() - 2)));
         examples.add(code);
      }
      add(examples, BorderLayout.SOUTH);
   }

   public BreakConditions conditions() { return current; }

   public void setConditions(BreakConditions rules) {
      current = rules;
      model.clear();
      model.addAll(rules.expressions());
   }

   public void clear() {
      input.setText("");
      setConditions(new BreakConditions(List.of()));
   }
}
