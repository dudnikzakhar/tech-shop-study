package ua.op.pcstore.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import ua.op.pcstore.dto.ApiErrorDto;

import java.util.List;
import java.util.Map;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(PriceChangedException.class)
    public Object handlePriceChanged(PriceChangedException ex, HttpServletRequest request, Model model) {
        if (isApiRequest(request)) {
            return ResponseEntity.status(ex.getStatus())
                    .body(ApiErrorDto.withDetails(
                            ex.getCode(),
                            ex.getMessage(),
                            ex.getStatus().value(),
                            Map.of("changes", ex.getChanges())
                    ));
        }
        return renderErrorPage(ex.getStatus(), ex.getMessage(), model);
    }

    @ExceptionHandler(DomainException.class)
    public Object handleDomainException(DomainException ex, HttpServletRequest request, Model model) {
        log.warn("Domain error [{}] on {}: {}", ex.getCode(), request.getRequestURI(), ex.getMessage());
        if (isApiRequest(request)) {
            return ResponseEntity.status(ex.getStatus())
                    .body(ApiErrorDto.of(ex.getCode(), ex.getMessage(), ex.getStatus().value()));
        }
        return renderErrorPage(ex.getStatus(), ex.getMessage(), model);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request, Model model) {
        List<ApiErrorDto.FieldErrorItem> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> new ApiErrorDto.FieldErrorItem(err.getField(), err.getDefaultMessage()))
                .toList();
        if (isApiRequest(request)) {
            return ResponseEntity.badRequest()
                    .body(ApiErrorDto.withFields("VALIDATION_ERROR", "Перевірте коректність введених даних", 400, fieldErrors));
        }
        return renderErrorPage(HttpStatus.BAD_REQUEST, "Перевірте коректність введених даних", model);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public Object handleOptimisticLock(OptimisticLockingFailureException ex, HttpServletRequest request, Model model) {
        String message = "Запис було змінено іншим користувачем. Оновіть сторінку та повторіть дію.";
        log.warn("Optimistic locking conflict on {}", request.getRequestURI());
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ApiErrorDto.of("CONCURRENT_MODIFICATION", message, 409));
        }
        return renderErrorPage(HttpStatus.CONFLICT, message, model);
    }

    @ExceptionHandler(Exception.class)
    public Object handleUnexpected(Exception ex, HttpServletRequest request, Model model) {
        log.error("Unexpected error on {}", request.getRequestURI(), ex);
        String safeMessage = "Виникла внутрішня помилка сервера. Спробуйте пізніше.";
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiErrorDto.of("INTERNAL_ERROR", safeMessage, 500));
        }
        return renderErrorPage(HttpStatus.INTERNAL_SERVER_ERROR, safeMessage, model);
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String accept = request.getHeader("Accept");
        return uri.startsWith("/api/") || (accept != null && accept.contains("application/json"));
    }

    private ModelAndView renderErrorPage(HttpStatus status, String message, Model model) {
        ModelAndView mv = new ModelAndView("error/error", status);
        mv.addObject("statusCode", status.value());
        mv.addObject("errorTitle", switch (status.value()) {
            case 403 -> "Доступ заборонено";
            case 404 -> "Сторінку або запис не знайдено";
            case 409 -> "Конфлікт операції";
            default -> "Помилка обробки запиту";
        });
        mv.addObject("errorMessage", message);
        return mv;
    }
}
