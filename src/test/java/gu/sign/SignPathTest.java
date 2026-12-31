package gu.sign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 결재선 문자열: 사번,이름,종류,직위||... 화면에서 보낸 값이므로 이름과 순서를 그대로 믿지 않는다.
 */
class SignPathTest {
    private SignSvc signSvc;

    @BeforeEach
    void setUp() {
        SignMapper mapper = mock(SignMapper.class);
        // 9번은 퇴사한 직원
        when(mapper.selectSignUser(any())).thenAnswer(call -> ((List<?>) call.getArgument(0)).stream().map(String::valueOf).filter(no -> !"9".equals(no))
                .map(SignPathTest::user).collect(Collectors.toList()));
        signSvc = new SignSvc(null, mapper, mock(PlatformTransactionManager.class), null, null, null, null, null);
    }

    private static SignVO user(String userno) {
        SignVO user = new SignVO();
        user.setUserno(userno);
        user.setUsernm("직원" + userno);
        user.setUserpos("0" + userno.charAt(0));
        return user;
    }

    @Test
    @DisplayName("기안자가 맨 앞에 오고, 이름은 DB의 것을 쓴다")
    void parse() {
        List<SignVO> list = signSvc.parseSignPath("2,바꾼이름,2,01||3,직원3,3,01||", "1", null);
        assertEquals("1,직원1,0,01||2,직원2,2,02||3,직원3,3,03||", signSvc.makeSignPath(list));
    }

    @Test
    @DisplayName("중복, 기안자 자신, 형식이 다른 값은 뺀다")
    void ignore() {
        List<SignVO> list = signSvc.parseSignPath("2,가,2||2,가,1||1,나,2||x,다,2||4,라,9||5||", "1", null);
        assertEquals(List.of("1", "2"), list.stream().map(SignVO::getUserno).toList());
    }

    @Test
    @DisplayName("사용할 수 없는 계정이 있으면 상신할 때는 막고, 임시저장할 때는 이름을 알려준다")
    void lost() {
        assertThrows(IllegalArgumentException.class, () -> signSvc.parseSignPath("9,퇴사자,2||", "1", null));
        List<String> removed = new ArrayList<String>();
        signSvc.parseSignPath("9,퇴사자,2||", "1", removed);
        assertEquals(List.of("퇴사자"), removed);
    }

    @Test
    @DisplayName("결재자 수를 제한한다")
    void limit() {
        String path = IntStream.range(100, 200).mapToObj(no -> no + ",가,2||").collect(Collectors.joining());
        assertThrows(IllegalArgumentException.class, () -> signSvc.parseSignPath(path, "1", null));
    }
}
