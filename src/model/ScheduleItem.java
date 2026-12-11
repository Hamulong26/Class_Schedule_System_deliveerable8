package model;

public class ScheduleItem {
    private int scheduleId;
    private String subjectCode;
    private String subjectTitle;
    private String section;
    private String room;
    private String day;
    private String startTime;
    private String endTime;
    private int units;

    public ScheduleItem(int scheduleId, String subjectCode, String subjectTitle,
                        String section, String room, String day,
                        String startTime, String endTime, int units) {
        this.scheduleId = scheduleId;
        this.subjectCode = subjectCode;
        this.subjectTitle = subjectTitle;
        this.section = section;
        this.room = room;
        this.day = day;
        this.startTime = startTime;
        this.endTime = endTime;
        this.units = units;
    }

    public int getScheduleId() { return scheduleId; }
    public String getSubjectCode() { return subjectCode; }
    public String getSubjectTitle() { return subjectTitle; }
    public String getSection() { return section; }
    public String getRoom() { return room; }
    public String getDay() { return day; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public int getUnits() { return units; }
}