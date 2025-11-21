<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    // Ensure user is logged in
    String username = (String) session.getAttribute("username");
    if (username == null || username.trim().isEmpty()) {
        response.sendRedirect("index.jsp?message=Please+login+first");
        return;
    }

    // Ensure CSRF token exists
    String csrfToken = (String) session.getAttribute("csrfToken");
    if (csrfToken == null) {
        // Something went wrong (no token). Force logout to be safe.
        session.invalidate();
        response.sendRedirect("index.jsp?message=Session+error,+please+login+again");
        return;
    }

    String message = request.getParameter("message");
%>

<jsp:useBean id="helper" class="mainpagehelper.MainPageHelper" />

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>Manage Users</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/css/bootstrap.min.css" rel="stylesheet">
</head>
<body class="bg-light">
    <div class="container mt-5 p-4 bg-white rounded shadow">
        <h1 class="text-center text-primary mb-4">Manage Users</h1>

        <div class="d-flex justify-content-between align-items-center mb-3">
            <p class="mb-0">Welcome, <b><%= session.getAttribute("username") %></b></p>
            <a href="Validate?logout=true" class="btn btn-outline-danger btn-sm">Logout</a>
        </div>

        <h2>Add User</h2>
        <form action="UserServices" method="POST">
            <input type="hidden" name="csrfToken" value="<%= csrfToken %>" />
            <div class="mb-2">
                <label class="form-label">Username:</label>
                <input class="form-control" type="text" name="username" required />
            </div>
            <div class="mb-2">
                <label class="form-label">Password:</label>
                <input class="form-control" type="password" name="password" required />
            </div>
            <input class="btn btn-primary" type="submit" value="Add User" />
        </form>

        <% if (message != null) { %>
            <div class="alert alert-info text-center mt-3"><%= message %></div>
        <% } %>

        <h4 class="mt-4">List of Users</h4>
        <!-- Helper returns an HTML table (unchanged). We then use JS to replace any delete links with safe POST forms -->
        <div id="userTableContainer">
            <%= helper.getUserTable((String)session.getAttribute("username")) %>
        </div>

        <!--
            If MainPageHelper prints links like:
                <a href="UserServices?delete=carla">Delete</a>
            then the script below will convert those anchors into small POST forms that include the CSRF token.
            This avoids editing MainPageHelper.
        -->
        <script>
            (function() {
                var csrfToken = "<%= csrfToken %>";
                // Find links that look like UserServices?delete=<user>
                var container = document.getElementById('userTableContainer');
                if (!container) return;
                // Use querySelectorAll to find anchors with href containing "UserServices?delete="
                var anchors = container.querySelectorAll('a[href*="UserServices?delete="]');
                anchors.forEach(function(a) {
                    try {
                        // Extract username from href query param
                        var href = a.getAttribute('href');
                        var url = new URL(href, window.location.origin);
                        var deleteUser = url.searchParams.get('delete');
                        if (!deleteUser) return;

                        // Create a form element to replace the anchor
                        var form = document.createElement('form');
                        form.method = 'POST';
                        form.action = 'UserServices';
                        form.style.display = 'inline';

                        // hidden input for delete
                        var inpDel = document.createElement('input');
                        inpDel.type = 'hidden';
                        inpDel.name = 'delete';
                        inpDel.value = deleteUser;
                        form.appendChild(inpDel);

                        // hidden input for CSRF token
                        var inpCsrf = document.createElement('input');
                        inpCsrf.type = 'hidden';
                        inpCsrf.name = 'csrfToken';
                        inpCsrf.value = csrfToken;
                        form.appendChild(inpCsrf);

                        // create a submit button styled like the link text
                        var btn = document.createElement('button');
                        btn.type = 'submit';
                        btn.className = 'btn btn-link p-0';
                        btn.style.border = 'none';
                        btn.style.background = 'none';
                        btn.style.color = '#0d6efd';
                        btn.style.textDecoration = 'underline';
                        btn.innerText = a.innerText || 'Delete';
                        btn.onclick = function() {
                            return confirm('Delete user ' + deleteUser + '?');
                        };
                        form.appendChild(btn);

                        // Replace anchor with form
                        a.parentNode.replaceChild(form, a);
                    } catch (e) {
                        // In very old browsers URL might not exist; in that case do nothing
                        console.log('CSRF helper conversion error: ', e);
                    }
                });
            })();
        </script>
    </div>
</body>
</html>
