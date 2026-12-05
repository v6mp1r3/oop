// One car in the input is broken. Checked: whoever reads cars MUST decide what to do with it
// (we log it, count it as rejected and continue with the next car).
public class InvalidCarException extends Exception {

    private static final long serialVersionUID = 1L;

    public InvalidCarException(String reason) {
        super(reason);
    }
}
