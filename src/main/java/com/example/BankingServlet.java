package com.example;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@WebServlet("/bank")
public class BankingServlet extends HttpServlet {
    // Demo-only in-memory storage. All data is lost when Tomcat restarts.
    private static final Map<String, User> USERS = new ConcurrentHashMap<>();

    private static class User {
        final String name, password;
        BigDecimal balance = new BigDecimal("1000.00");
        final List<String> history = Collections.synchronizedList(new ArrayList<>());
        User(String name, String password) { this.name=name; this.password=password; }
    }

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String action=req.getParameter("action");
        HttpSession session=req.getSession();
        try {
            if ("register".equals(action)) {
                String name=req.getParameter("name"), email=normal(req.getParameter("email"));
                String password=req.getParameter("password");
                if(name.isEmpty() || email.isEmpty() || password==null || password.length()<8)
                    throw new IllegalArgumentException("Enter valid details. Password must be at least 8 characters.");
                if(USERS.putIfAbsent(email,new User(name,password))!=null)
                    throw new IllegalArgumentException("Email already registered.");
                session.setAttribute("message","Account created. Please log in.");
                resp.sendRedirect("login.jsp"); return;
            }
            if ("login".equals(action)) {
                String email=normal(req.getParameter("email"));
                User u=USERS.get(email);
                if(u==null || !u.password.equals(req.getParameter("password")))
                    throw new IllegalArgumentException("Invalid email or password.");
                session.setAttribute("email",email);
                session.setAttribute("name",u.name);
                resp.sendRedirect("bank"); return;
            }
            if ("logout".equals(action)) {
                session.invalidate(); resp.sendRedirect("login.jsp"); return;
            }
            User current=current(session);
            BigDecimal amount=new BigDecimal(req.getParameter("amount"));
            if(amount.compareTo(BigDecimal.ZERO)<=0 || amount.scale()>2)
                throw new IllegalArgumentException("Enter an amount greater than zero with up to 2 decimals.");
            synchronized(current) {
                if("deposit".equals(action)) {
                    current.balance=current.balance.add(amount);
                    current.history.add("Deposit: +₹"+amount);
                } else if("withdraw".equals(action)) {
                    if(current.balance.compareTo(amount)<0) throw new IllegalArgumentException("Insufficient balance.");
                    current.balance=current.balance.subtract(amount);
                    current.history.add("Withdrawal: -₹"+amount);
                } else if("transfer".equals(action)) {
                    String recipient=normal(req.getParameter("recipient"));
                    User target=USERS.get(recipient);
                    if(target==null) throw new IllegalArgumentException("Recipient account not found.");
                    if(target==current) throw new IllegalArgumentException("Cannot transfer to your own account.");
                    synchronized(target) {
                        if(current.balance.compareTo(amount)<0) throw new IllegalArgumentException("Insufficient balance.");
                        current.balance=current.balance.subtract(amount);
                        target.balance=target.balance.add(amount);
                    }
                    current.history.add("Transfer to "+recipient+": -₹"+amount);
                    target.history.add("Transfer received from "+normal((String)session.getAttribute("email"))+": +₹"+amount);
                } else throw new IllegalArgumentException("Unknown action.");
            }
            resp.sendRedirect("bank");
        } catch(Exception ex) {
            session.setAttribute("message", ex instanceof NumberFormatException ? "Enter a valid amount." : ex.getMessage());
            String target="register".equals(action)?"register.jsp":"login".equals(action)?"login.jsp":"bank";
            resp.sendRedirect(target);
        }
    }

    @Override protected void doGet(HttpServletRequest req,HttpServletResponse resp)
            throws ServletException,IOException {
        HttpSession s=req.getSession(false);
        if(s==null || s.getAttribute("email")==null) { resp.sendRedirect("login.jsp"); return; }
        User u=USERS.get((String)s.getAttribute("email"));
        if(u==null) { s.invalidate(); resp.sendRedirect("login.jsp"); return; }
        synchronized(u) {
            req.setAttribute("balance",u.balance);
            req.setAttribute("history",new ArrayList<>(u.history));
        }
        req.getRequestDispatcher("/dashboard.jsp").forward(req,resp);
    }

    private static User current(HttpSession s) {
        String email=(String)s.getAttribute("email");
        User u=USERS.get(email);
        if(u==null) throw new IllegalArgumentException("Please log in again.");
        return u;
    }
    private static String normal(String value) { return value==null?"":value.trim().toLowerCase(Locale.ROOT); }
}
