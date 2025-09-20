package com.zodiac.filter;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.*;
import java.io.IOException;

// Below code completely for API KEY. If API Key not required, we can remove this section.
@WebFilter(urlPatterns = {"/api/secure/*"}) //Works only for secure type APIs if required.
public class AuthFilterAPI implements Filter {
    private static final String API_KEY = "APIKEY123456789";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String apiKeyHeader = req.getHeader("X-API-KEY");
        if (apiKeyHeader != null && apiKeyHeader.equals(API_KEY)) {
            chain.doFilter(request, response); // valid key → allow
        } else {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write("{\"error\":\"Invalid API Key\"}");
        }
    }
}