package se.poochoo;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.sql.Date;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import se.locutus.util.Clock;
import se.poochoo.proto.Messages.UserFeedbackRequest;
import se.poochoo.proto.Messages.UserFeedbackResponse;

public class UserFeedbackHandler {

  public static final String FEEDBACK_DIR = "./userfeedback/";

  public static List<String> listAllFeedbackFiles() {
    File file = new File(FEEDBACK_DIR);
    List<String> fileList = new ArrayList<String>();
    String[] list = file.list();
    if (list != null) {
      for (String fileName : list) {
        fileList.add(fileName);
      }
    }
    Collections.sort(fileList);
    Collections.reverse(fileList);
    return fileList;
  }

  private void ensureDirExists() {
    File dir = new File(FEEDBACK_DIR);
    if (!dir.exists()) {
      dir.mkdirs();
    }
  }

  private OutputStream createOutputStream() throws IOException {
    ensureDirExists();
    DateFormat df = new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss-SSS");
    String fileName = FEEDBACK_DIR +
        df.format(new Date(Clock.currentTimeMillis())) +
        "-UserFeedbackRequest.proto";
    File file = new File(fileName);
    file.createNewFile();
    return new FileOutputStream(file);
  }

  private void writeToFile(UserFeedbackRequest request) throws IOException {
    OutputStream stream = createOutputStream();
    stream.write(request.toByteArray());
  }

  public UserFeedbackResponse handle(UserFeedbackRequest request) {
    boolean success = true;
    try {
      writeToFile(request);
    } catch (IOException e) {
      e.printStackTrace();
      success = false;
    }
    return UserFeedbackResponse.newBuilder()
        .setSuccess(success)
        .build();
  }
}
