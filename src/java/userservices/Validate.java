package userservices;

import java.io.IOException;
import java.sql.*;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet(name = "Validate", urlPatterns = {"/Validate"})
public class Validate extends HttpServlet {

    // Database connection parameters - keep them consistent with your environment
    private static final String DB_URL = "jdbc:mariadb://localhost:3306/assign3users";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "admin123";

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, ClassNotFoundException, SQLException {

        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String logout = request.getParameter("logout");

        if (logout != null) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            response.sendRedirect("index.jsp?message=Logged out");
            return;
        }

        if (username != null && password != null && !username.equals("") && !password.equals("")) {
            if (validate(username, password)) {
                // create or get existing session
                HttpSession session = request.getSession(true);
                session.setAttribute("username", username);

                // Generate CSRF token at login and save in session
                SecureRandom secure = new SecureRandom();
                byte[] tokenBytes = new byte[24];
                secure.nextBytes(tokenBytes);
                String csrfToken = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
                session.setAttribute("csrfToken", csrfToken);

                // Also make it available as request attribute for immediate rendering if needed
                request.setAttribute("csrfToken", csrfToken);

                response.setContentType("text/html;charset=UTF-8");
                response.sendRedirect("mainpage.jsp");
            } else {
                response.sendRedirect("index.jsp?message=Invalid username or password!");
            }
        } else {
            response.sendRedirect("index.jsp?message=Both username and password are required!");
        }
    }

    // Validate login using PreparedStatement to avoid SQL injection
    private boolean validate(String username, String password) throws ClassNotFoundException, SQLException {
        boolean valid = false;

        Class.forName("org.mariadb.jdbc.Driver");

        String sql = "SELECT 1 FROM users WHERE username = ? AND password = ? LIMIT 1";
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    valid = true;
                }
            }
        }

        return valid;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            // Login/logout are handled in processRequest which supports GET for logout
            processRequest(request, response);
        } catch (ClassNotFoundException | SQLException ex) {
            Logger.getLogger(Validate.class.getName()).log(Level.SEVERE, null, ex);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Server error");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            processRequest(request, response);
        } catch (ClassNotFoundException | SQLException ex) {
            Logger.getLogger(Validate.class.getName()).log(Level.SEVERE, null, ex);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Server error");
        }
    }

    @Override
    public String getServletInfo() {
        return "Login validation servlet";
    }
}
