package id.ac.ui.cs.advprog.kebun.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.Assert;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** The other services identify themselves with a shared token instead of a user JWT. */
public class InternalApiTokenFilter extends OncePerRequestFilter {

    static final String AUTHORITY = "INTERNAL_SERVICE";

    private final String expectedToken;

    public InternalApiTokenFilter(String expectedToken) {
        Assert.hasText(expectedToken, "AUTH_INTERNAL_API_TOKEN must be set");
        this.expectedToken = expectedToken;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/internal/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (expectedToken.equals(request.getHeader("X-Internal-Api-Token"))) {
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                    "internal-service", null, AuthorityUtils.createAuthorityList(AUTHORITY)));
        }
        chain.doFilter(request, response);
    }
}
