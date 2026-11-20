package com.example.leaveservice.Exceptions.AttendanceExceptions;

public class AlreadyCheckedOutException extends RuntimeException {
  public AlreadyCheckedOutException() {
    super("You have already checked out today");
  }
}
