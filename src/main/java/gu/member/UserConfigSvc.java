package gu.member;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import gu.admin.ui.UiSvc;
import gu.common.Field3VO;
import gu.common.TtlCache;

/**
 * 개인 설정. COM_USERCONFIG에 항목별로 저장하고, 정하지 않은 항목은 저장하지 않는다.
 */
@Service
public class UserConfigSvc {
    private final MemberMapper memberMapper;
    private final TransactionTemplate tx;
    private final UiSvc uiSvc;

    public UserConfigSvc(MemberMapper memberMapper, TransactionTemplate tx, UiSvc uiSvc) {
        this.memberMapper = memberMapper;
        this.tx = tx;
        this.uiSvc = uiSvc;
    }

    // 모든 화면에서 조회한다
    private final TtlCache<String, UserConfig> cache = new TtlCache<String, UserConfig>(60);

    public UserConfig selectConfig(String userno) {
        return cache.get(userno, () -> {
            Map<String, String> config = new HashMap<String, String>();
            memberMapper.selectUserConfigList(userno).forEach(row -> config.put(row.getField1(), row.getField2()));
            return new UserConfig(config);
        });
    }

    /**
     * 전달한 항목만 저장한다. 고를 수 없는 값이면 정하지 않은 것으로 하고, 모르는 항목은 무시한다.
     */
    public void saveConfig(String userno, Map<String, String> config) {
        tx.executeWithoutResult(status -> UserConfig.VALUES.forEach((key, values) -> {
            if (config.containsKey(key)) {
                save(userno, key, values.contains(config.get(key)) ? config.get(key) : "");
            }
        }));
        cache.remove(userno);
    }

    /**
     * 화면에 표시할 알림을 저장. 관리자가 끈 메뉴는 설정 화면에 없으므로 이전 값을 유지한다.
     */
    public void saveAlert(String userno, List<String> alertOn) {
        List<String> old = selectConfig(userno).getMutes();
        List<String> mutes = UserConfig.ALERTS.stream().filter(menu -> uiSvc.isOn(menu) ? !alertOn.contains(menu) : old.contains(menu)).toList();
        save(userno, UserConfig.MUTE, String.join(",", mutes));
        cache.remove(userno);
    }

    private void save(String userno, String key, String value) {
        Field3VO param = new Field3VO(userno, key, value);
        if (value.isEmpty()) {
            memberMapper.deleteUserConfig(param);
        } else {
            memberMapper.saveUserConfig(param);
        }
    }

    /**
     * 로그인한 뒤에 열 화면. 관리자가 끈 메뉴의 화면이면 대시보드
     */
    public String selectHome(String userno) {
        String home = selectConfig(userno).getHome();
        return home.isEmpty() || !uiSvc.isUrlOn(home) ? "index" : home;
    }
}
