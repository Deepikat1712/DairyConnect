package com.dairyconnect.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.support.RequestContextUtils;
import org.springframework.web.servlet.FlashMap;
import java.net.URI;

/**
 * Business rule violations are shown as a red message on the page the user came from,
 * so controllers stay short and every error message is clear.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public String business(BusinessException ex, HttpServletRequest request) { return back(request, ex.getMessage()); }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public String badInput(Exception ex, HttpServletRequest request) { return back(request, "Some of the values you entered are invalid. Please check the form and try again."); }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public String conflict(Exception ex, HttpServletRequest request) { return back(request, "Someone else changed this at the same time. Please refresh and try again."); }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public String integrity(Exception ex, HttpServletRequest request) { return back(request, "That change conflicts with existing data. Please try again."); }

    private String back(HttpServletRequest request, String message) {
        FlashMap flash = RequestContextUtils.getOutputFlashMap(request);
        flash.put("error", message);
        String referer = request.getHeader("Referer");
        if (referer != null) {
            try {
                URI uri = URI.create(referer);
                if (uri.getRawPath() != null && uri.getRawPath().startsWith("/")) {
                    return "redirect:" + uri.getRawPath() + (uri.getRawQuery() != null ? "?" + uri.getRawQuery() : "");
                }
            } catch (IllegalArgumentException ignored) { }
        }
        return "redirect:/dashboard";
    }
}
