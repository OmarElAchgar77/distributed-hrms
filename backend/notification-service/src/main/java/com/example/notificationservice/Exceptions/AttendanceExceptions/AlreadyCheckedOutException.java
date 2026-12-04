package com.example.notificationservice.Exceptions.AttendanceExceptions;

public class AlreadyCheckedOutException extends RuntimeException {
  public AlreadyCheckedOutException() {
    super("You have already checked out today");
  }
}
