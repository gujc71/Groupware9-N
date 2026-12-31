package gu.member;

import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Service;

import gu.attend.AttendMapper;
import gu.common.CryptoUtil;
import gu.common.Field3VO;
import gu.common.PasswordUtil;
import gu.common.SearchVO;
import gu.common.TotpUtil;
import gu.messenger.MessengerMapper;

@Service
public class MemberSvc {

    static final String LOGIN_FAIL = "아이디 또는 비밀번호가 맞지 않습니다. 5번 틀리면 10분 동안 로그인할 수 없습니다.";

    private static final String OTP_KEY = "login.otp";      // COM_CONFIG

    private final AttendMapper attendMapper;
    private final MemberMapper memberMapper;
    private final MessengerMapper messengerMapper;

    public MemberSvc(AttendMapper attendMapper, MemberMapper memberMapper, MessengerMapper messengerMapper) {
        this.attendMapper = attendMapper;
        this.memberMapper = memberMapper;
        this.messengerMapper = messengerMapper;
    }    
        
    public Integer selectSearchMemberCount(SearchVO param) {
        return memberMapper.selectSearchMemberCount(param);
    }
    
    public List<?> selectSearchMemberList(SearchVO param) {
        return memberMapper.selectSearchMemberList(param);
    }
    
    /**
     * 아이디와 비밀번호 확인. 로그인할 수 없으면 이유를 IllegalArgumentException으로 알린다.
     * 2단계 인증을 사용하면 인증번호까지 확인해야 로그인이 끝난다.
     */
    public UserVO login(LoginVO param) {
        UserVO user = memberMapper.selectMemberForLogin(param);
        if (user == null) {
            PasswordUtil.matches(param.getUserpw(), null);
            throw new IllegalArgumentException(LOGIN_FAIL);
        }
        checkLock(user.getUserno());
        if (!PasswordUtil.matches(param.getUserpw(), user.getUserpw())) {
            throw new IllegalArgumentException(LOGIN_FAIL);
        }
        if (PasswordUtil.isOld(user.getUserpw())) {
            memberMapper.updatePasswordHash(new Field3VO(user.getUserno(), PasswordUtil.hash(param.getUserpw()), null));
        }
        if (!isOtpOn() || !"A".equals(user.getUserstatus())) {     // 인증번호를 확인하기 전에는 실패 횟수를 지우지 않는다
            memberMapper.updateLoginSuccess(user.getUserno());
        }
        user.setUserpw(null);
        return user;
    }

    private void checkLock(String userno) {
        if (memberMapper.updateLoginTry(userno) == 0) {
            throw new IllegalArgumentException("로그인에 여러 번 실패해서 잠긴 계정입니다. 10분 뒤에 다시 시도하거나 관리자에게 문의해 주세요.");
        }
    }

    /**
     * 2단계 인증 사용 여부. 관리자가 정하고(adminSecurity) 모든 계정에 적용한다.
     */
    public boolean isOtpOn() {
        return "Y".equals(messengerMapper.selectConfigOne(OTP_KEY));
    }

    public void saveOtpOn(boolean on) {
        attendMapper.saveConfig(new Field3VO(OTP_KEY, on ? "Y" : "N", null));
    }

    /**
     * 로그인할 때의 인증번호 확인.
     */
    public void checkOtp(String userno, String code) {
        checkLock(userno);
        String secret = memberMapper.selectOtpSecret(userno);
        long step = secret == null ? -1 : TotpUtil.verify(CryptoUtil.decrypt(secret), code, 0);
        if (step < 0 || memberMapper.updateOtpUsed(new Field3VO(userno, String.valueOf(step), null)) == 0) {
            throw new IllegalArgumentException("인증번호가 맞지 않습니다. 이미 사용한 번호라면 다음 번호를 입력해 주세요.");
        }
        memberMapper.updateLoginSuccess(userno);
    }

    public boolean checkPassword(String userno, String userpw) {
        return PasswordUtil.matches(userpw, memberMapper.selectPasswordHash(userno));
    }

    /**
     * 로그인할 때의 인증 앱 등록. 앱에 표시된 번호가 맞아야 한다.
     */
    public void insertOtp(String userno, String secret, String code) {
        long step = TotpUtil.verify(secret, code, 0);
        if (step < 0) {
            throw new IllegalArgumentException("인증번호가 맞지 않습니다. 휴대폰의 시간이 정확한지 확인해 주세요.");
        }
        if (memberMapper.updateOtpSecret(new Field3VO(userno, CryptoUtil.encrypt(secret), String.valueOf(step))) == 0) {
            throw new IllegalArgumentException("이미 인증 앱을 등록한 계정입니다. 등록한 앱의 번호를 입력해 주세요.");
        }
        memberMapper.updateLoginSuccess(userno);
    }

    /**
     * 등록한 인증 앱을 지운다. 다음에 로그인할 때 다시 등록한다.
     */
    public void deleteOtp(String userno) {
        memberMapper.deleteOtpSecret(userno);
    }
    
    public UserVO selectMemberForSession(String param) {
        return memberMapper.selectMemberForSession(param);
    }

    public List<UserVO> selectDemoUserList() {
        return memberMapper.selectDemoUserList();
    }

    /**
     * 콤마로 구분된 사용자 번호 중 사용 중인 계정만 반환.
     */
    public List<String> selectActiveUsernos(String usernos) {
        List<String> nos = Arrays.stream((usernos == null ? "" : usernos).split(",")).map(String::trim)
                .filter(s -> s.matches("\\d{1,9}")).distinct().toList();
        return nos.isEmpty() ? nos : memberMapper.selectActiveUsernos(nos);
    }

    public void insertLogIn(String param) {
        memberMapper.insertLogIn(param);
    }

    public void insertLogOut(String param) {
        memberMapper.insertLogOut(param);
    }
    
}
