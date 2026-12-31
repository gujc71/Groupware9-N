package gu.common;

import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

/**
 * 컨트롤러에서 처리하지 않은 UserError를 안내한다. Ajax는 400과 메시지를 보내고 groupware.js에서 표시한다.
 */
@ControllerAdvice
public class ErrorAdvice {

    /**
     * VO의 @NotBlank, @Size 등에 맞지 않는 입력. 숫자 자리에 글자를 보낸 것처럼 화면에서 나올 수 없는 요청은 스프링이 400으로 처리한다.
     */
    @ExceptionHandler
    public Object invalid(HttpServletRequest request, MethodArgumentNotValidException ex) throws MethodArgumentNotValidException {
        if (ex.getFieldErrors().isEmpty() || ex.getFieldErrors().stream().anyMatch(FieldError::isBindingFailure)) {
            throw ex;
        }
        return message(request, ex.getFieldErrors().get(0).getDefaultMessage());
    }

    @ExceptionHandler
    public Object userError(HttpServletRequest request, UserError ex) {
        return message(request, ex.getMessage());
    }

    private static Object message(HttpServletRequest request, String message) {
        if ("XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON).body(Map.of("message", message));
        }
        return new ModelAndView("common/message", "msg", message);
    }
}
