package hms.model;

/** A small immutable data class: fields describe the logged-in user. */
public final class User {
    public final int id;
    public final String username;
    public final String role;

    public User(int id, String username, String role) {
        this.id = id;
        this.username = username;
        this.role = role;
    }

    public boolean isAdmin() { return "ADMIN".equals(role); }

    public static void requireLogin(User user) {
        if (user == null || (!user.isAdmin() && !"RECEPTIONIST".equals(user.role))) {
            throw new IllegalArgumentException("Please log in with an authorized account.");
        }
    }

    public static void requireAdmin(User user) {
        requireLogin(user);
        if (!user.isAdmin()) throw new IllegalArgumentException("Only an admin can change doctor information.");
    }
}
