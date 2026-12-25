package kickc.ide.ui;

import javax.swing.*;
import java.awt.*;

/** A toolbar that reports the height of all wrapped rows to BorderLayout's north and south slots. */
public final class ToolRow extends JPanel {
   public ToolRow(int horizontalGap, int verticalGap) {
      super(new FlowLayout(FlowLayout.LEFT, horizontalGap, verticalGap));
   }

   @Override public Dimension getPreferredSize() {
      Dimension size = super.getPreferredSize();
      if(getWidth() <= 0 || size.width <= getWidth()) return size;
      var flow = (FlowLayout)getLayout();
      Insets insets = getInsets();
      int width = getWidth() - insets.left - insets.right - 2 * flow.getHgap();
      int height = insets.top + insets.bottom + 2 * flow.getVgap();
      int used = 0, row = 0;
      for(Component item : getComponents()) {
         if(!item.isVisible()) continue;
         Dimension d = item.getPreferredSize();
         // FlowLayout checks whether the next component fits before adding its leading gap.
         if(used > 0 && used + d.width > width) {
            height += row + flow.getVgap();
            used = row = 0;
         }
         if(used > 0) used += flow.getHgap();
         used += d.width;
         row = Math.max(row, d.height);
      }
      return new Dimension(size.width, height + row);
   }
}
