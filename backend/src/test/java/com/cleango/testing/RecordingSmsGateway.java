package com.cleango.testing;

import com.cleango.notification.service.SmsGateway;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Keeps sent SMS so that tests can read verification codes. */
public class RecordingSmsGateway implements SmsGateway {

  private static final Pattern CODE = Pattern.compile("\\b(\\d{6})\\b");

  private final List<Map.Entry<String, String>> sent = new CopyOnWriteArrayList<>();

  @Override
  public void send(String phone, String text) {
    sent.add(Map.entry(phone, text));
  }

  /** The code from the latest SMS to the phone. */
  public String lastCodeFor(String phone) {
    for (int i = sent.size() - 1; i >= 0; i--) {
      if (sent.get(i).getKey().equals(phone)) {
        Matcher matcher = CODE.matcher(sent.get(i).getValue());
        if (matcher.find()) {
          return matcher.group(1);
        }
      }
    }
    throw new AssertionError("No SMS code sent to " + phone);
  }
}
