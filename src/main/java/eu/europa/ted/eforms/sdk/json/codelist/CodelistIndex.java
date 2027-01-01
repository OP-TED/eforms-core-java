package eu.europa.ted.eforms.sdk.json.codelist;

import java.io.Serializable;
import java.util.List;

public class CodelistIndex implements Serializable {
  private static final long serialVersionUID = -6549217565224309697L;

  private List<CodelistIndexEntry> codelists;

  public List<CodelistIndexEntry> getCodelists() {
    return codelists;
  }
}
