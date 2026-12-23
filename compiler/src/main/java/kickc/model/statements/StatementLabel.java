package kickc.model.statements;

import kickc.model.Comment;
import kickc.model.values.LabelRef;
import kickc.model.Program;

import java.util.List;

/**
 * Single Static Assignment Form Statement Jump target.
 */
public class StatementLabel extends StatementBase {

   private LabelRef label;

   public StatementLabel(LabelRef label, StatementSource source, List<Comment> comments) {
      super(source, comments);
      this.label = label;
   }

   public LabelRef getLabel() {
      return label;
   }

   @Override
   public String toString(Program program, boolean aliveInfo) {
      return super.idxString() + label.getFullName() + ":" + (aliveInfo ? super.aliveString(program) : "");
   }

}
