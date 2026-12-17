package com.loadloop.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Renders user-friendly Midnight Cargo error pages instead of stack traces.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNotFound(ResourceNotFoundException ex, Model model, HttpServletRequest request) {
        model.addAttribute("statusCode", 404);
        model.addAttribute("errorTitle", "Route Not Found");
        model.addAttribute("errorMessage", ex.getMessage());
        model.addAttribute("requestPath", request.getRequestURI());
        return "error";
    }

    @ExceptionHandler({UnauthorizedActionException.class, AccessDeniedException.class})
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String handleForbidden(Exception ex, Model model, HttpServletRequest request) {
        model.addAttribute("statusCode", 403);
        model.addAttribute("errorTitle", "Access Restricted");
        model.addAttribute("errorMessage", ex.getMessage());
        model.addAttribute("requestPath", request.getRequestURI());
        return "error";
    }

    @ExceptionHandler(BusinessRuleException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleBusinessRule(BusinessRuleException ex, Model model, HttpServletRequest request) {
        model.addAttribute("statusCode", 400);
        model.addAttribute("errorTitle", "Action Could Not Be Completed");
        model.addAttribute("errorMessage", ex.getMessage());
        model.addAttribute("requestPath", request.getRequestURI());
        return "error";
    }
}
