package userservices;

import java.io.IOException;
import java.sql.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet(name = "UserServices", urlPatterns = {"/UserServices"})
public class UserServices extends HttpServlet {

    // Database connection parameters - keep them consistent with your environment
    private static final String DB_URL = "jdbc:mariadb://localhost:3306/assign3users?allowMultiQueries=true";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "admin123";

    /**
     * Processes requests for POST method only (state changes).
     */
    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, ClassNotFoundException, SQLException {

        // Ensure user is logged in (session must exist)
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            response.sendRedirect("index.jsp?message=Please+login+first");
            return;
        }

        // Validate CSRF token: token must be present in session and request
        String sessionToken = (String) session.getAttribute("csrfToken");
        String paramToken = request.getParameter("csrfToken");
        if (sessionToken == null || paramToken == null || !sessionToken.equals(paramToken)) {
            // Invalid or missing token
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "CSRF token missing or invalid");
            return;
        }

        // Get parameters
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String delete = request.getParameter("delete");

        // Add user (if username & password provided)
        if (username != null && password != null && !username.trim().isEmpty() && !password.trim().isEmpty()) {
            // Use PreparedStatement to prevent SQL injection
            String sql = "INSERT INTO users (username, password, admin) VALUES (?, ?, 0)";
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, username);
                ps.setString(2, password);
                ps.executeUpdate();
            }

            response.sendRedirect("mainpage.jsp?message=User+added+to+database");
            return;
        }

        // Delete user (if delete parameter provided)
        if (delete != null && !delete.trim().isEmpty()) {
            // Optional: prevent deleting the currently logged-in user
            String loggedIn = (String) session.getAttribute("username");
            if (loggedIn != null && loggedIn.equals(delete)) {
                response.sendRedirect("mainpage.jsp?message=You+cannot+delete+your+own+account");
                return;
            }

            // Optional: verify logged-in user is admin before deleting
            // (If you have admin column, add a check here. For now we proceed.)
            String sql = "DELETE FROM users WHERE username = ?";
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, delete);
                int rows = ps.executeUpdate();
                if (rows > 0) {
                    response.sendRedirect("mainpage.jsp?message=User+deleted+from+database");
                } else {
                    response.sendRedirect("mainpage.jsp?message=Delete+failed+or+user+not+found");
                }
            }
            return;
        }

        // If we get here nothing matched
        response.sendRedirect("mainpage.jsp?message=No+action+performed");
    }

    // Helper to get DB connection
    private Connection getConnection() throws ClassNotFoundException, SQLException {
        Class.forName("org.mariadb.jdbc.Driver");
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    // Disallow GET for state-changing operations
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED, "GET not allowed for state changes.");
    }

    // Allow POST and call processRequest
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            processRequest(request, response);
        } catch (ClassNotFoundException | SQLException ex) {
            Logger.getLogger(UserServices.class.getName()).log(Level.SEVERE, null, ex);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Server error");
        }
    }

    @Override
    public String getServletInfo() {
        return "User services: add/delete users (CSRF protected)";
    }
}
