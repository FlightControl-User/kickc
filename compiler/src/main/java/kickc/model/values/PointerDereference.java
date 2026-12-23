package kickc.model.values;

/** A dereferenced pointer */
public interface PointerDereference extends LValue {

   RValue getPointer();

   void setPointer(RValue pointer);


}
