package gu.mail;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import jakarta.mail.Address;
import jakarta.mail.FetchProfile;
import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.UIDFolder;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.search.AndTerm;
import jakarta.mail.search.BodyTerm;
import jakarta.mail.search.FlagTerm;
import jakarta.mail.search.FromStringTerm;
import jakarta.mail.search.OrTerm;
import jakarta.mail.search.RecipientStringTerm;
import jakarta.mail.search.SearchTerm;
import jakarta.mail.search.SubjectTerm;

import org.eclipse.angus.mail.iap.Response;
import org.eclipse.angus.mail.imap.IMAPFolder;
import org.eclipse.angus.mail.imap.IMAPMessage;
import org.eclipse.angus.mail.imap.IMAPStore;
import org.eclipse.angus.mail.imap.protocol.IMAPResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import gu.common.Lang;
import gu.common.UserError;

/**
 * 메일 서버(IMAP)의 메일함과 메일을 다룬다. 메일은 서버에 저장하지 않고 브라우저에 전달만 한다. (js/mail.js)
 * 메일은 UID로 구분한다. UID는 메일함 안에서만 유일하고, 메일함의 UIDVALIDITY가 바뀌면 모두 무효가 된다.
 */
public class ImapClient {
    static final Logger LOGGER = LoggerFactory.getLogger(ImapClient.class);
    static final int FIRST = 1000;          // 처음 여는 메일함에서 받을 메일 수
    static final int PAGE = 500;            // 한 번에 받을 새 메일 수
    static final int OLDER = 200;           // 한 번에 받을 이전 메일 수
    static final int SEARCH = 200;          // 검색 결과의 최대 수
    static final int MAX_STATUS = 30;       // 안 읽은 메일 수를 조회할 메일함 수. 메일함마다 요청하므로 제한한다

    /** 메일함 이름으로 종류를 찾는다. 메일 서버가 종류를 알려주지 않을 때 사용한다 */
    private static final Map<String, List<String>> ROLE_NAMES = Map.of(
            "sent", List.of("sent", "sent items", "sent messages", "sent mail", "보낸메일함", "보낸편지함", "보낸 메일함"),
            "trash", List.of("trash", "deleted items", "deleted messages", "휴지통", "지운편지함", "지운 편지함"),
            "junk", List.of("junk", "junk e-mail", "junk email", "spam", "스팸메일함", "스팸편지함", "스팸함"),
            "drafts", List.of("drafts", "draft", "임시보관함", "임시 보관함"));
    private static final List<String> ROLE_ORDER = List.of("inbox", "", "sent", "drafts", "junk", "trash", "all");

    public record FolderInfo(String name, String text, String role, int unread) {}

    public record Summary(long uid, String subject, String from, String fromMail, String to, long date, int size, boolean attach, boolean seen, boolean flagged) {}

    /**
     * 메일함의 변경 사항. uids: 받아 둔 범위에서 남아 있는 메일, unseen/flagged: 그중 안 읽은 메일과 별표한 메일 ("1:5,7" 형식)
     * reset: 받아 둔 목록을 버리고 새로 시작. more: 새 메일이 더 있음. done: 더 이전의 메일이 없음
     */
    public record Changes(long uidvalidity, boolean reset, long min, long next, boolean done, boolean more, int unread,
            String uids, String unseen, String flagged, List<Summary> messages) {}

    public record Older(long min, boolean done, List<Summary> messages) {}

    /** 안 읽은 메일 확인 결과 (MailWatcher) */
    public record Check(long uidvalidity, long last, long[] unseen) {}

    @FunctionalInterface
    private interface FolderWork<T> {
        T run(IMAPFolder folder) throws MessagingException, IOException;
    }

    private ImapClient() {
    }

    private static <T> T open(IMAPStore store, String name, int mode, FolderWork<T> work) throws MessagingException, IOException {
        IMAPFolder folder = (IMAPFolder) store.getFolder(name);
        folder.open(mode);
        try {
            return work.run(folder);
        } finally {
            if (folder.isOpen()) {
                folder.close(false);        // true면 다른 프로그램이 삭제 표시한 메일까지 지운다
            }
        }
    }

    /**
     * 목록을 받은 뒤에 메일함이 다시 만들어졌으면 UID가 다른 메일을 가리킬 수 있으므로 중단한다.
     */
    private static void checkValidity(IMAPFolder folder, long uidvalidity) throws MessagingException {
        if (folder.getUIDValidity() != uidvalidity) {
            throw new UserError("메일함이 바뀌었습니다. 목록을 새로 고친 뒤 다시 시도해 주세요.");
        }
    }

    /* ---------- 메일함 */

    static List<FolderInfo> selectFolders(IMAPStore store) throws MessagingException {
        List<FolderInfo> ret = new ArrayList<FolderInfo>();
        int count = 0;
        for (Folder item : store.getDefaultFolder().list("*")) {
            if ((item.getType() & Folder.HOLDS_MESSAGES) == 0) {
                continue;
            }
            IMAPFolder folder = (IMAPFolder) item;
            String role = getRole(folder);
            int unread = 0;
            if ((role.isEmpty() || "inbox".equals(role) || "junk".equals(role)) && count++ < MAX_STATUS) {
                try {
                    unread = Math.max(0, folder.getUnreadMessageCount());
                } catch (MessagingException ex) {       // 열 수 없는 메일함
                    LOGGER.debug("unread: {}", ex.getMessage());
                }
            }
            ret.add(new FolderInfo(folder.getFullName(), getText(folder, role), role, unread));
        }
        ret.sort(Comparator.comparingInt((FolderInfo f) -> ROLE_ORDER.indexOf(f.role())).thenComparing(FolderInfo::text));
        return ret;
    }

    private static String getText(IMAPFolder folder, String role) throws MessagingException {
        return switch (role) {
            case "inbox" -> "받은 메일";
            case "sent" -> "보낸 메일";
            case "drafts" -> "임시 보관함";
            case "junk" -> "스팸";
            case "trash" -> "휴지통";
            case "all" -> "전체 메일";
            default -> folder.getFullName().replace(folder.getSeparator(), '/');
        };
    }

    private static String getRole(IMAPFolder folder) throws MessagingException {
        if ("INBOX".equalsIgnoreCase(folder.getFullName())) {
            return "inbox";
        }
        for (String attr : folder.getAttributes()) {
            switch (attr.toLowerCase(Locale.ROOT)) {
                case "\\sent": return "sent";
                case "\\trash": return "trash";
                case "\\junk": return "junk";
                case "\\drafts": return "drafts";
                case "\\all": return "all";
                default:
            }
        }
        String name = folder.getName().toLowerCase(Locale.ROOT);
        return ROLE_NAMES.entrySet().stream().filter(e -> e.getValue().contains(name)).map(Map.Entry::getKey).findFirst().orElse("");
    }

    /**
     * 종류에 해당하는 메일함의 이름. 없으면 null
     */
    static String findFolder(IMAPStore store, String role) throws MessagingException {
        String ret = null;
        for (Folder item : store.getDefaultFolder().list("*")) {
            IMAPFolder folder = (IMAPFolder) item;
            if ((folder.getType() & Folder.HOLDS_MESSAGES) == 0 || !role.equals(getRole(folder))) {
                continue;
            }
            // 이름만 같은 메일함보다 메일 서버가 알려준 메일함을 사용한다
            if (Arrays.stream(folder.getAttributes()).anyMatch(("\\" + role)::equalsIgnoreCase)) {
                return folder.getFullName();
            }
            if (ret == null) {
                ret = folder.getFullName();
            }
        }
        return ret;
    }

    static void saveFolder(IMAPStore store, String before, String name) throws MessagingException {
        IMAPFolder target = (IMAPFolder) store.getFolder(name);
        if (target.exists()) {
            throw new UserError("같은 이름의 메일함이 있습니다.");
        }
        boolean ok;
        if (before == null || before.isEmpty()) {
            ok = target.create(Folder.HOLDS_MESSAGES);
        } else {
            ok = getOwnFolder(store, before).renameTo(target);
        }
        if (!ok) {
            throw new UserError("메일 서버에서 메일함을 저장하지 못했습니다. 이름을 확인해 주세요.");
        }
        target.setSubscribed(true);
    }

    static void deleteFolder(IMAPStore store, String name) throws MessagingException {
        IMAPFolder folder = getOwnFolder(store, name);
        if (folder.getMessageCount() > 0) {
            throw new UserError("메일이 들어 있는 메일함은 삭제할 수 없습니다. 먼저 메일을 옮기거나 삭제해 주세요.");
        }
        if (!folder.delete(false)) {
            throw new UserError("메일함을 삭제하지 못했습니다. 하위 메일함이 있는지 확인해 주세요.");
        }
    }

    private static IMAPFolder getOwnFolder(IMAPStore store, String name) throws MessagingException {
        IMAPFolder folder = (IMAPFolder) store.getFolder(name);
        if (!folder.exists() || !getRole(folder).isEmpty()) {
            throw new UserError("바꿀 수 없는 메일함입니다.");
        }
        return folder;
    }

    /* ---------- 목록 */

    /**
     * 받아 둔 목록(min 이상, next 미만)에서 달라진 것과 새 메일. next가 0이면 처음 여는 메일함이다.
     */
    static Changes selectChanges(IMAPStore store, String name, long uidvalidity, long min, long next) throws MessagingException, IOException {
        return open(store, name, Folder.READ_ONLY, folder -> {
            long valid = folder.getUIDValidity();
            boolean reset = next <= 0 || valid != uidvalidity;
            long[] all = searchUid(folder, "UNDELETED");
            long[] news;
            boolean more = false;
            if (reset) {
                news = Arrays.copyOfRange(all, Math.max(0, all.length - FIRST), all.length);
            } else {
                news = Arrays.stream(all).filter(uid -> uid >= next).toArray();
                more = news.length > PAGE;
                news = Arrays.copyOf(news, Math.min(news.length, PAGE));
            }
            long newMin = !reset ? min : news.length == 0 ? 1 : news[0];
            long newNext = news.length > 0 ? news[news.length - 1] + 1 : reset ? 1 : next;
            long[] unseen = searchUid(folder, "UNDELETED UNSEEN");
            return new Changes(valid, reset, newMin, newNext, all.length == 0 || all[0] >= newMin, more, unseen.length,
                    toRanges(all, newMin, newNext), toRanges(unseen, newMin, newNext), toRanges(searchUid(folder, "UNDELETED FLAGGED"), newMin, newNext),
                    toSummaries(folder, news));
        });
    }

    /**
     * min보다 이전에 받은 메일.
     */
    static Older selectOlder(IMAPStore store, String name, long uidvalidity, long min) throws MessagingException, IOException {
        return open(store, name, Folder.READ_ONLY, folder -> {
            checkValidity(folder, uidvalidity);
            long[] before = Arrays.stream(searchUid(folder, "UNDELETED")).filter(uid -> uid < min).toArray();
            long[] part = Arrays.copyOfRange(before, Math.max(0, before.length - OLDER), before.length);
            return new Older(part.length == 0 ? min : part[0], part.length == before.length, toSummaries(folder, part));
        });
    }

    /**
     * 제목, 본문, 보낸 사람, 받는 사람에서 검색. 최근 메일부터 SEARCH개까지
     */
    static List<Summary> search(IMAPStore store, String name, long uidvalidity, String keyword) throws MessagingException, IOException {
        return open(store, name, Folder.READ_ONLY, folder -> {
            checkValidity(folder, uidvalidity);
            SearchTerm term = new AndTerm(new FlagTerm(new Flags(Flags.Flag.DELETED), false), new OrTerm(new SearchTerm[] {
                    new SubjectTerm(keyword), new BodyTerm(keyword), new FromStringTerm(keyword), new RecipientStringTerm(Message.RecipientType.TO, keyword)}));
            Message[] found = folder.search(term);
            return toSummaries(folder, Arrays.copyOfRange(found, Math.max(0, found.length - SEARCH), found.length));
        });
    }

    static Check check(IMAPStore store) throws MessagingException, IOException {
        return open(store, "INBOX", Folder.READ_ONLY, folder -> {
            long[] unseen = searchUid(folder, "UNDELETED UNSEEN");
            long last = Math.max(folder.getUIDNext() - 1, unseen.length == 0 ? 0 : unseen[unseen.length - 1]);
            return new Check(folder.getUIDValidity(), last, unseen);
        });
    }

    /**
     * UID SEARCH. 메일이 많아도 번호만 한 줄로 받으므로 빠르다. 결과는 오름차순
     */
    private static long[] searchUid(IMAPFolder folder, String criteria) throws MessagingException {
        return (long[]) folder.doCommand(protocol -> {
            Response[] responses = protocol.command("UID SEARCH " + criteria, null);
            LongStream.Builder uids = LongStream.builder();
            for (int i = 0; i < responses.length; i++) {
                if (responses[i] instanceof IMAPResponse res && res.keyEquals("SEARCH")) {
                    for (long uid = res.readLong(); uid != -1; uid = res.readLong()) {
                        uids.add(uid);
                    }
                    responses[i] = null;
                }
            }
            protocol.notifyResponseHandlers(responses);
            protocol.handleResult(responses[responses.length - 1]);
            return uids.build().sorted().distinct().toArray();
        });
    }

    /**
     * min 이상 next 미만의 번호를 "1:5,7" 형식으로 줄인다. 사이에 빠진 번호가 있으면 나눈다.
     */
    static String toRanges(long[] uids, long min, long next) {
        StringBuilder ret = new StringBuilder();
        for (int i = 0; i < uids.length; i++) {
            if (uids[i] < min || uids[i] >= next) {
                continue;
            }
            int end = i;
            while (end + 1 < uids.length && uids[end + 1] == uids[end] + 1 && uids[end + 1] < next) {
                end++;
            }
            ret.append(ret.isEmpty() ? "" : ",").append(uids[i]);
            if (end > i) {
                ret.append(':').append(uids[end]);
            }
            i = end;
        }
        return ret.toString();
    }

    private static List<Summary> toSummaries(IMAPFolder folder, long[] uids) throws MessagingException {
        return uids.length == 0 ? List.of() : toSummaries(folder, folder.getMessagesByUID(uids));
    }

    private static List<Summary> toSummaries(IMAPFolder folder, Message[] found) throws MessagingException {
        Message[] msgs = Arrays.stream(found).filter(Objects::nonNull).toArray(Message[]::new);     // 그사이 지워진 메일
        FetchProfile fp = new FetchProfile();
        fp.add(FetchProfile.Item.ENVELOPE);
        fp.add(FetchProfile.Item.FLAGS);
        fp.add(FetchProfile.Item.CONTENT_INFO);
        fp.add(UIDFolder.FetchProfileItem.UID);
        folder.fetch(msgs, fp);

        List<Summary> ret = new ArrayList<Summary>();
        for (Message msg : msgs) {
            if (!msg.isExpunged() && !msg.isSet(Flags.Flag.DELETED)) {
                ret.add(toSummary(folder, msg));
            }
        }
        return ret;
    }

    private static Summary toSummary(IMAPFolder folder, Message msg) throws MessagingException {
        long uid = folder.getUID(msg);
        boolean seen = msg.isSet(Flags.Flag.SEEN);
        boolean flagged = msg.isSet(Flags.Flag.FLAGGED);
        try {
            Address[] from = msg.getFrom();
            InternetAddress sender = from != null && from.length > 0 && from[0] instanceof InternetAddress addr ? addr : null;
            Date date = msg.getReceivedDate() != null ? msg.getReceivedDate() : msg.getSentDate();
            return new Summary(uid, cut(msg.getSubject(), 300), sender == null ? "" : getName(sender), sender == null ? "" : cut(sender.getAddress(), 200),
                    getNames(msg.getRecipients(Message.RecipientType.TO)), date == null ? 0 : date.getTime(), msg.getSize(), hasFile(msg), seen, flagged);
        } catch (MessagingException | RuntimeException ex) {        // 형식이 잘못된 메일도 목록에는 표시한다
            LOGGER.warn("summary: folder={}, uid={}", folder.getFullName(), uid, ex);
            return new Summary(uid, Lang.translate("(표시할 수 없는 메일)"), "", "", "", 0, 0, false, seen, flagged);
        }
    }

    private static String getName(InternetAddress address) {
        String name = address.getPersonal();
        return cut(name == null || name.isBlank() ? address.getAddress() : name, 100);
    }

    private static String getNames(Address[] list) {
        return list == null ? "" : cut(Stream.of(list).limit(5).map(a -> a instanceof InternetAddress addr ? getName(addr) : a.toString()).collect(Collectors.joining(", ")), 300);
    }

    private static String cut(String str, int length) {
        return str == null ? "" : str.length() <= length ? str : str.substring(0, length);
    }

    /**
     * 첨부파일이 있는지. 메일의 구조(BODYSTRUCTURE)만 보므로 내용을 받지 않는다. 본문에 넣은 이미지는 제외한다.
     */
    private static boolean hasFile(Part part) {
        try {
            if (part.isMimeType("multipart/*")) {
                Multipart list = (Multipart) part.getContent();
                for (int i = 0; i < list.getCount(); i++) {
                    if (hasFile(list.getBodyPart(i))) {
                        return true;
                    }
                }
                return false;
            }
            if (Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition())) {
                return true;
            }
            return part.getFileName() != null && !Part.INLINE.equalsIgnoreCase(part.getDisposition()) && !part.isMimeType("image/*");
        } catch (MessagingException | IOException | RuntimeException ex) {
            return false;
        }
    }

    /* ---------- 메일 */

    /**
     * 원문을 그대로 전달한다. 읽음으로 바꾸지 않는다.
     */
    static void writeRaw(IMAPStore store, String name, long uidvalidity, long uid, OutputStream out) throws MessagingException, IOException {
        open(store, name, Folder.READ_ONLY, folder -> {
            checkValidity(folder, uidvalidity);
            IMAPMessage msg = (IMAPMessage) folder.getMessageByUID(uid);
            if (msg == null) {
                throw new UserError("메일 서버에 없는 메일입니다. 다른 곳에서 옮기거나 삭제했을 수 있습니다.");
            }
            msg.setPeek(true);
            try (InputStream in = msg.getMimeStream()) {
                in.transferTo(out);
            }
            return null;
        });
    }

    static void saveFlag(IMAPStore store, String name, long uidvalidity, long[] uids, Flags.Flag flag, boolean value) throws MessagingException, IOException {
        open(store, name, Folder.READ_WRITE, folder -> {
            checkValidity(folder, uidvalidity);
            folder.setFlags(getMessages(folder, uids), new Flags(flag), value);
            return null;
        });
    }

    static void move(IMAPStore store, String name, long uidvalidity, long[] uids, String target) throws MessagingException, IOException {
        if (name.equals(target)) {
            return;
        }
        Folder to = store.getFolder(target);
        if (!to.exists()) {
            throw new UserError("메일함이 없습니다: " + target);
        }
        boolean canMove = store.hasCapability("MOVE");
        boolean canExpunge = store.hasCapability("UIDPLUS");
        open(store, name, Folder.READ_WRITE, folder -> {
            checkValidity(folder, uidvalidity);
            Message[] msgs = getMessages(folder, uids);
            if (msgs.length == 0) {
                return null;
            }
            if (canMove) {
                folder.moveMessages(msgs, to);
            } else {
                folder.copyMessages(msgs, to);
                remove(folder, msgs, canExpunge);
            }
            return null;
        });
    }

    /**
     * 휴지통으로 옮긴다. 휴지통에 있는 메일이면 완전히 삭제한다.
     */
    static void delete(IMAPStore store, String name, long uidvalidity, long[] uids) throws MessagingException, IOException {
        String trash = findFolder(store, "trash");
        if (trash == null) {
            trash = "Trash";
            if (!store.getFolder(trash).create(Folder.HOLDS_MESSAGES)) {
                throw new UserError("메일 서버에 휴지통이 없어서 삭제하지 못했습니다.");
            }
        }
        if (!trash.equals(name)) {
            move(store, name, uidvalidity, uids, trash);
            return;
        }
        boolean canExpunge = store.hasCapability("UIDPLUS");
        open(store, name, Folder.READ_WRITE, folder -> {
            checkValidity(folder, uidvalidity);
            remove(folder, getMessages(folder, uids), canExpunge);
            return null;
        });
    }

    /**
     * 삭제 표시를 하고 지운다. 고른 메일만 지우는 기능(UIDPLUS)이 없는 서버에서는 다른 프로그램이 표시한 메일까지 지워지지 않도록
     * 표시만 한다. 표시한 메일은 목록에서 제외하므로(UNDELETED) 화면에서는 똑같이 없어진다.
     */
    private static void remove(IMAPFolder folder, Message[] msgs, boolean canExpunge) throws MessagingException {
        if (msgs.length == 0) {
            return;
        }
        folder.setFlags(msgs, new Flags(Flags.Flag.DELETED), true);
        if (canExpunge) {
            folder.expunge(msgs);
        }
    }

    private static Message[] getMessages(IMAPFolder folder, long[] uids) throws MessagingException {
        return Arrays.stream(folder.getMessagesByUID(uids)).filter(Objects::nonNull).toArray(Message[]::new);
    }

    /**
     * 보낸 메일을 보낸 메일함에 넣는다. 메일 서버가 이미 넣었으면 하지 않는다.
     */
    static void appendSent(IMAPStore store, MimeMessage msg) throws MessagingException, IOException {
        String sent = findFolder(store, "sent");
        if (sent == null) {
            sent = "Sent";
            store.getFolder(sent).create(Folder.HOLDS_MESSAGES);
        }
        String id = msg.getMessageID();
        boolean saved = open(store, sent, Folder.READ_ONLY, folder -> {
            int count = folder.getMessageCount();
            if (count == 0) {
                return false;
            }
            Message[] last = folder.getMessages(Math.max(1, count - 9), count);
            FetchProfile fp = new FetchProfile();
            fp.add(FetchProfile.Item.ENVELOPE);
            folder.fetch(last, fp);
            for (Message item : last) {
                if (id != null && id.equals(((MimeMessage) item).getMessageID())) {
                    return true;
                }
            }
            return false;
        });
        if (!saved) {
            msg.setFlag(Flags.Flag.SEEN, true);
            store.getFolder(sent).appendMessages(new Message[] {msg});
        }
    }
}
