package gu.mail;

//http://blog.daum.net/toddryu/49

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Properties;

import jakarta.activation.DataHandler;
import jakarta.activation.FileDataSource;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.internet.MimeUtility;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import gu.common.FileUtil;
import gu.common.FileVO;

public class MailSender {

    static final Logger LOGGER = LoggerFactory.getLogger(MailSender.class);
	private String smtpHost;
	private String smtpPort;		// "465";
	private String smtpAccount;
	private String smtpPassword;
	private String smtpUsernm;

	public MailSender(String host, String port, String user, String usernm, String pw) {
		this.smtpHost = host;
		this.smtpPort = port;
		this.smtpAccount = user;
		this.smtpUsernm = usernm;
		this.smtpPassword = pw;
	}
	
	/**
	 * 465 포트는 SSL, 나머지는 STARTTLS. 암호화하지 않은 접속으로는 보내지 않는다.
	 * inreplyto: 답장이면 원래 메일의 Message-ID. 보낸 메일을 반환한다(보낸 메일함에 넣을 때 사용)
	 */
	public MimeMessage send(List<String> to, List<String> cc, List<String> bcc, String subject, String contents, List<FileVO> files, List<File> images, String inreplyto) throws MessagingException {
		Properties props = new Properties();
		props.put("mail.smtp.host", smtpHost);
		props.put("mail.smtp.port", smtpPort);
		props.put("mail.smtp.auth", "true");
		if ("465".equals(smtpPort)) {
			props.put("mail.smtp.ssl.enable", "true");
		} else {
			props.put("mail.smtp.starttls.enable", "true");
			props.put("mail.smtp.starttls.required", "true");
		}
		props.put("mail.smtp.ssl.checkserveridentity", "true");
		props.put("mail.smtp.connectiontimeout", "10000");
		props.put("mail.smtp.timeout", "30000");
		props.put("mail.smtp.writetimeout", "30000");

		// getDefaultInstance는 처음 만든 세션(다른 사용자의 계정)을 계속 반환하므로 사용하지 않는다.
		Session session = Session.getInstance(props, new jakarta.mail.Authenticator() {
			protected PasswordAuthentication getPasswordAuthentication() {
				return new PasswordAuthentication(smtpAccount, smtpPassword);
			}
		});

		MimeMessage msg = new MimeMessage(session);
		try {
			msg.setFrom(new InternetAddress(smtpAccount, smtpUsernm, "UTF-8"));
		} catch (UnsupportedEncodingException e) {
			LOGGER.error("send mail", e);
		}
		msg.setRecipients(Message.RecipientType.TO, toAddresses(to));
		msg.setRecipients(Message.RecipientType.CC, toAddresses(cc));
		msg.setRecipients(Message.RecipientType.BCC, toAddresses(bcc));
		msg.setSubject(subject, "UTF-8");
		msg.setSentDate(new Date());
		if (inreplyto != null) {
			msg.setHeader("In-Reply-To", inreplyto);
			msg.setHeader("References", inreplyto);
		}
		setBody(msg, contents == null ? "" : contents, files, images);

		Transport.send(msg);
		return msg;
	}

	/**
	 * 본문, 본문 이미지(cid), 첨부파일.
	 */
	private void setBody(MimeMessage msg, String contents, List<FileVO> files, List<File> images) throws MessagingException {
		if (files.isEmpty() && images.isEmpty()) {
			msg.setContent(contents, "text/html;charset=UTF-8");
			return;
		}
		MimeMultipart body = new MimeMultipart("related");
		MimeBodyPart html = new MimeBodyPart();
		html.setContent(contents, "text/html;charset=UTF-8");
		body.addBodyPart(html);
		for (File image : images) {
			MimeBodyPart part = new MimeBodyPart();
			part.setDataHandler(new DataHandler(new FileDataSource(image) {
				public String getContentType() {
					return getImageType(image);
				}
			}));
			part.setContentID("<" + image.getName() + "@groupware>");
			part.setDisposition(MimeBodyPart.INLINE);
			body.addBodyPart(part);
		}

		MimeMultipart mixed = new MimeMultipart("mixed");
		MimeBodyPart bodyPart = new MimeBodyPart();
		bodyPart.setContent(body);
		mixed.addBodyPart(bodyPart);
		for (FileVO file : files) {
			MimeBodyPart part = new MimeBodyPart();
			part.setDataHandler(new DataHandler(new FileDataSource(FileUtil.getFile(file.getRealname()))));
			try {
				part.setFileName(MimeUtility.encodeText(file.getFilename(), "UTF-8", "B"));
			} catch (UnsupportedEncodingException ex) {
				throw new MessagingException("filename", ex);
			}
			part.setDisposition(MimeBodyPart.ATTACHMENT);
			mixed.addBodyPart(part);
		}
		msg.setContent(mixed);
	}

	private static String getImageType(File image) {
		try (InputStream in = new FileInputStream(image)) {
			String type = URLConnection.guessContentTypeFromStream(new BufferedInputStream(in));
			return type == null ? "application/octet-stream" : type;
		} catch (IOException ex) {
			return "application/octet-stream";
		}
	}

	private InternetAddress[] toAddresses(List<String> mailList) throws MessagingException {
		List<InternetAddress> addressTo = new ArrayList<InternetAddress>();
		for (String mail : mailList) {
			if ("".equals(mail.trim())) continue;
			InternetAddress address = new InternetAddress(mail.trim());
			try {
				address.setPersonal(address.getPersonal(), "UTF-8");		// 한글 이름
			} catch (UnsupportedEncodingException ex) {
				LOGGER.error("toAddresses", ex);
			}
			addressTo.add(address);
		}
		return addressTo.toArray(new InternetAddress[0]);
	}
}
