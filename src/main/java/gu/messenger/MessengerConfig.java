package gu.messenger;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 메신저 운영 설정. COM_CONFIG에 msg.으로 시작하는 이름으로 저장한다.
 * keepdays: 메시지 보관 일수(0이면 계속 보관), recalldays: 회수한 메시지의 내용을 보관할 일수,
 * keephours: 화면을 켜 두면 로그인을 유지할 시간(0이면 유지하지 않음), maxmember: 그룹 대화방의 인원, blockext: 보낼 수 없는 확장자
 */
public record MessengerConfig(int keepdays, int recalldays, int keephours, int maxmember, String blockext) {
    static final String BLOCKEXT = "exe,com,bat,cmd,scr,pif,msi,msp,dll,cpl,hta,js,jse,vbs,vbe,wsf,wsh,ps1,psm1,jar,lnk,reg,scf,chm,iso,img,apk";

    static MessengerConfig of(Map<String, String> config) {
        return new MessengerConfig(toInt(config.get("msg.keepdays"), 0, 0, 3650), toInt(config.get("msg.recalldays"), 30, 0, 3650),
                toInt(config.get("msg.keephours"), 0, 0, 12), toInt(config.get("msg.maxmember"), 100, 2, 300),
                config.get("msg.blockext") == null ? BLOCKEXT : config.get("msg.blockext"));
    }

    static int toInt(String str, int base, int min, int max) {
        return str == null || !str.matches("\\d{1,5}") ? base : Math.max(min, Math.min(max, Integer.parseInt(str)));
    }

    public int getKeepdays() {
        return keepdays;
    }

    public int getRecalldays() {
        return recalldays;
    }

    public int getKeephours() {
        return keephours;
    }

    public int getMaxmember() {
        return maxmember;
    }

    public String getBlockext() {
        return blockext;
    }

    /**
     * 보낼 수 없는 파일인지. 윈도우는 이름 끝의 점과 공백을 무시하므로 빼고 비교한다.
     */
    boolean isBlocked(String filename) {
        String name = filename == null ? "" : filename.replaceAll("[.\\s]+$", "").toLowerCase();
        Set<String> exts = Arrays.stream(blockext.split(",")).map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toSet());
        return exts.contains(name.substring(name.lastIndexOf('.') + 1));
    }
}
