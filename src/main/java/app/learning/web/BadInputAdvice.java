package app.learning.web;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/** Turns bad input from a form (like an unknown course id) into a 400 page instead of a 500. */
@ControllerAdvice
public class BadInputAdvice {

    @ExceptionHandler(IllegalArgumentException.class)
    String badInput(IllegalArgumentException exception, HttpServletResponse response, Model model) {
        response.setStatus(400);
        model.addAttribute("status", 400);
        return "error";
    }
}
