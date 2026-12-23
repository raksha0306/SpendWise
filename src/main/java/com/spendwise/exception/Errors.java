package com.spendwise.exception;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.beans.TypeMismatchException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;

@ControllerAdvice
public class Errors {
    @ExceptionHandler({Missing.class,IllegalArgumentException.class,BindException.class,
            DataIntegrityViolationException.class,HttpMessageNotReadableException.class,TypeMismatchException.class})
    Object error(Exception ex,HttpServletRequest request) {
        int status = ex instanceof Missing ? 404 : 400;
        String message = status==404 ? "Record not found." : "Check the supplied values and date formats.";
        if (ex instanceof IllegalArgumentException) message = ex.getMessage();
        if (ex instanceof DataIntegrityViolationException) message = "Duplicate or linked record. Review your changes.";
        if (ex instanceof BindException binding && binding.getFieldError()!=null) {
            var field = binding.getFieldError();
            message = field.getField() + ": " + (field.isBindingFailure() ? "Enter a valid value." : field.getDefaultMessage());
        }
        if (request.getRequestURI().startsWith("/api/"))
            return ResponseEntity.status(status).body(Map.of("error",message));
        ModelAndView view = new ModelAndView("error","notice",message);
        view.setStatus(org.springframework.http.HttpStatus.valueOf(status));
        return view;
    }
}
