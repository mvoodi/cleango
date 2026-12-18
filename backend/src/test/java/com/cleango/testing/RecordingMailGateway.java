package com.cleango.testing;

import com.cleango.notification.service.MailGateway;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Keeps sent letters instead of sending them. */
public class RecordingMailGateway extends MailGateway {

  private static final Pattern CODE = Pattern.compile("\\b(\\d{6})\\b");

  /** A letter as it would be sent. */
  public record Letter(String to, String subject, String text) {
  }

  private final List<Letter> sent = new CopyOnWriteArrayList<>();

  public RecordingMailGateway() {
    super(null, false, "test@cleango.local", false);
  }

  @Override
  public void send(String to, String subject, String text) {
    sent.add(new Letter(to, subject, text));
  }

  public List<Letter> lettersTo(String email) {
    return sent.stream().filter(letter -> letter.to().equals(email)).toList();
  }

  /** The code from the latest letter to the address. */
  public String lastCodeFor(String email) {
    List<Letter> letters = lettersTo(email);
    for (int i = letters.size() - 1; i >= 0; i--) {
      Matcher matcher = CODE.matcher(letters.get(i).text());
      if (matcher.find()) {
        return matcher.group(1);
      }
    }
    throw new AssertionError("No code sent to " + email);
  }
}
