package library;

public class Author {

  private final int authorId;
  private final String firstName;
  private final String lastName;

  public Author(int authorId, String firstName, String lastName) {

    this.authorId = authorId;
    this.firstName = firstName;
    this.lastName = lastName;
  }

  public int getAuthorId() {
    return authorId;
  }

  public String getFirstName() {
    return firstName;
  }

  public String getLastName() {
    return lastName;
  }

  public String getAuthorInfo() {
    return authorId + " - " + firstName + " " + lastName;
  }

  @Override
  public String toString() {
    return getAuthorInfo();
  }
}
