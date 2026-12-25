package jp.neuroinf.abstracts.form;

import java.util.List;

import lombok.Value;

@Value
public class AbstractUpdateOwnersForm {

  // mail addresses; only the difference, so that simultaneous changes of others are kept
  private List<String> added;
  private List<String> removed;

}
