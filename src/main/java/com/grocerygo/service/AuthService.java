package com.grocerygo.service;

import com.grocerygo.model.Customer;
import com.grocerygo.model.User;
import com.grocerygo.repo.SessionRepository;
import com.grocerygo.repo.UserRepository;
import com.grocerygo.util.Ids;
import com.grocerygo.util.Passwords;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.regex.Pattern;

public class AuthService {
    private static final Pattern EMAIL_RE =
        Pattern.compile("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$");
    private static final long SESSION_DAYS = 30;

    private final UserRepository users;
    private final SessionRepository sessions;

    public AuthService(UserRepository users, SessionRepository sessions) {
        this.users = users;
        this.sessions = sessions;
    }

    public Customer register(String name, String email, String password) {
        if (name == null || name.isBlank())
            throw new ServiceException("invalid_name", "name is required");
        if (email == null || !EMAIL_RE.matcher(email).matches())
            throw new ServiceException("invalid_email", "valid email required");
        if (password == null || password.length() < 8)
            throw new ServiceException("weak_password", "password must be 8+ characters");
        if (users.findByEmail(email).isPresent())
            throw new ServiceException("email_taken", "an account with that email already exists");
        Customer c = new Customer(Ids.nextId("u"), name, email.toLowerCase(Locale.ROOT), Passwords.hash(password));
        users.save(c);
        return c;
    }

    public SessionRepository.Session login(String email, String password) {
        User u = users.findByEmail(email)
            .orElseThrow(() -> new ServiceException("bad_credentials", "invalid email or password"));
        if (u.getPasswordHash() == null || !Passwords.verify(password, u.getPasswordHash()))
            throw new ServiceException("bad_credentials", "invalid email or password");
        return issueSession(u);
    }

    // For demoing the staff/driver flows without a separate password screen.
    public SessionRepository.Session loginAs(String userId) {
        User u = users.findById(userId)
            .orElseThrow(() -> new ServiceException("not_found", "no such user"));
        return issueSession(u);
    }

    private SessionRepository.Session issueSession(User u) {
        Instant exp = Instant.now().plus(SESSION_DAYS, ChronoUnit.DAYS);
        return sessions.save(new SessionRepository.Session(Ids.session(), u.getId(), exp));
    }

    public User authenticate(String token) {
        SessionRepository.Session s = sessions.findByToken(token)
            .orElseThrow(() -> new ServiceException("unauthorized", "invalid or expired session"));
        return users.findById(s.userId())
            .orElseThrow(() -> new ServiceException("unauthorized", "session user missing"));
    }

    public void logout(String token) { sessions.delete(token); }
}
