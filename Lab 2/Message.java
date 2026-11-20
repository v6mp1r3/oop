// One message of the conversation. role is "system", "user" or "assistant".
public class Message {

    private final String role;
    private final String content;

    public Message(String role, String content) {
        this.role = role;
        this.content = content;
    }

    public static Message system(String content)    { return new Message("system", content); }
    public static Message user(String content)      { return new Message("user", content); }
    public static Message assistant(String content) { return new Message("assistant", content); }

    public String getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }

    @Override
    public String toString() {
        return role + ": " + content;
    }
}
