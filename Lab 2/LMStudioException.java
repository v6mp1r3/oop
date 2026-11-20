// AI-assisted: LM Studio integration
// Thrown by LMStudioClient when a request fails or the answer cannot be read.
public class LMStudioException extends Exception {

    private static final long serialVersionUID = 1L;

    public LMStudioException(String message) {
        super(message);
    }

    public LMStudioException(String message, Throwable cause) {
        super(message, cause);
    }
}
