package com.example.demo.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Locale;

/** Limites em memória para abuso básico de login, cadastro e upload. */
public class AuthRateLimitFilter extends OncePerRequestFilter
        implements AuthenticationFailureHandler, AuthenticationSuccessHandler {
    private static final long MINUTE = Duration.ofMinutes(1).toMillis();
    private static final long LOCK_TIME = Duration.ofMinutes(15).toMillis();
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Failure> failures = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String path = req.getRequestURI();
        String type = null;
        int limit = 0;
        if ("POST".equals(req.getMethod()) && "/login".equals(path)) { type = "login"; limit = 10; }
        else if ("POST".equals(req.getMethod()) && "/usuarios".equals(path)) { type = "cadastro"; limit = 5; }
        else if ("POST".equals(req.getMethod()) && path.matches("/usuarios/\\d+/avatar")) { type = "avatar"; limit = 10; }
        else if ("POST".equals(req.getMethod()) && "/api/progress".equals(path)) { type = "progress"; limit = 60; }
        if (type == null) { chain.doFilter(req, res); return; }

        long now = System.currentTimeMillis();
        String ip = req.getRemoteAddr();
        if ("login".equals(type)) {
            String email = req.getParameter("email");
            Failure failure = failures.get(email == null ? "" : email.trim().toLowerCase(Locale.ROOT));
            if (failure != null && failure.lockedUntil > now) { reject(res); return; }
        }
        String key = type + ":" + ip;
        Window window = windows.compute(key, (k, old) -> old == null || now - old.start >= MINUTE
                ? new Window(now, 1) : new Window(old.start, old.count + 1));
        if (window.count > limit) { reject(res); return; }
        chain.doFilter(req, res);
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest req, HttpServletResponse res, AuthenticationException ex)
            throws IOException {
        String email = req.getParameter("email");
        String key = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        long now = System.currentTimeMillis();
        failures.compute(key, (k, old) -> old == null || now - old.start >= LOCK_TIME
                ? new Failure(now, 1, 0) : old.count + 1 >= 5
                    ? new Failure(old.start, old.count + 1, now + LOCK_TIME)
                    : new Failure(old.start, old.count + 1, old.lockedUntil));
        res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest req, HttpServletResponse res,
                                        org.springframework.security.core.Authentication auth) throws IOException {
        failures.remove(req.getParameter("email") == null ? "" : req.getParameter("email").trim().toLowerCase(Locale.ROOT));
        res.setStatus(HttpServletResponse.SC_OK);
    }

    private void reject(HttpServletResponse res) throws IOException {
        res.setStatus(429);
        res.setHeader("Retry-After", "60");
        res.setContentType("application/json");
        res.getWriter().write("{\"message\":\"Muitas tentativas. Tente novamente mais tarde.\"}");
    }

    private record Window(long start, int count) {}
    private record Failure(long start, int count, long lockedUntil) {}
}
