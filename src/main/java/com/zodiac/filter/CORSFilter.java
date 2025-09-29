package com.zodiac.filter;

import java.io.IOException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletContext;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import javax.servlet.*;
import javax.servlet.http.*;
import javax.servlet.annotation.WebFilter;

/*
@WebFilter("/*") // Apply to all requests
public class CORSFilter implements Filter {

    private String apiKey; // Loaded from web.xml

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        ServletContext context = filterConfig.getServletContext();
        this.apiKey = context.getInitParameter("API_KEY");
        System.out.println("[CORSFilter] Loaded API_KEY=" + this.apiKey);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        // Allow CORS
        res.setHeader("Access-Control-Allow-Origin", "*");
        res.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        res.setHeader("Access-Control-Allow-Headers", "Content-Type, X-API-KEY");
        res.setHeader("Access-Control-Max-Age", "3600");

        // Preflight
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            res.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        String path = req.getRequestURI();

        // Skip check for JSPs, login, logout
        if (!path.contains("/api/") ||
                path.endsWith("/api/login") ||
                path.endsWith("/api/logout") ||
                path.endsWith("/api/managelogins")) {
            chain.doFilter(request, response);
            return;
        }

        System.out.println("[DEBUG] Path=" + path +
                ", Received X-API-KEY=" + req.getHeader("X-API-KEY") +
                ", Expected=" + apiKey);

        // Enforce API key
        String apiKeyHeader = req.getHeader("X-API-KEY");
        if (apiKeyHeader == null || !apiKeyHeader.equals(apiKey)) {
            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            res.getWriter().write("{\"error\": \"Invalid or missing API Key\"}");
            return;
        }

        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // Nothing
    }
}
*/ //Old CORSFilter.java code above.


@WebFilter("/*")
public class CORSFilter implements Filter {

    private String apiKey;

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // Load API key from web.xml context-param
        apiKey = filterConfig.getServletContext().getInitParameter("API_KEY");
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        // Allow all origins (you can restrict later)
        res.setHeader("Access-Control-Allow-Origin", "*");
        res.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        res.setHeader("Access-Control-Allow-Headers", "Content-Type, X-API-KEY");
        res.setHeader("Access-Control-Max-Age", "3600");

        // Handle preflight
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            res.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        String path = req.getRequestURI();

        // Skip dual auth for non-API paths (JSPs, HTML, static content)
        if (!path.contains("/api/")) {
            chain.doFilter(request, response);
            return;
        }

        // For /api/login and /api/logout, skip API key (they handle their own auth)
        if (path.endsWith("/api/login") || path.endsWith("/api/logout")) {
            chain.doFilter(request, response);
            return;
        }

        // Dual auth: session OR API key
        HttpSession session = req.getSession(false);
        boolean sessionValid = (session != null && "admin".equals(session.getAttribute("role")));

        String apiKeyHeader = req.getHeader("X-API-KEY");
        boolean apiKeyValid = (apiKeyHeader != null && apiKeyHeader.equals(apiKey));

        if (!sessionValid && !apiKeyValid) {
            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            res.getWriter().write("{\"error\": \"Invalid or missing API Key / Admin session\"}");
            return;
        }

        // All good: continue chain
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() { }
}
