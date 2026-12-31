package gu.common;

/**
 * 사용자가 고칠 수 있는 오류. 메시지를 화면에 그대로 보여준다. (ErrorAdvice)
 */
public class UserError extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public UserError(String message) {
        super(message);
    }
}
