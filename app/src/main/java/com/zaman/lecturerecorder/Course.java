package com.zaman.lecturerecorder;

import java.util.Arrays;
import java.util.List;

public final class Course {
    public final String name;
    public final String shortName;
    public final String about;
    public final int lectures;
    public final String[] topics;

    Course(String name, String shortName, String about, int lectures, String... topics) {
        this.name = name;
        this.shortName = shortName;
        this.about = about;
        this.lectures = lectures;
        this.topics = topics;
    }

    public String nextTopic() {
        return topics[lectures % topics.length];
    }

    public static final List<Course> ALL = Arrays.asList(
            new Course("Mobile App Development", "MAD",
                    "Activities, fragments, RecyclerView, Material Design, services and WorkManager.",
                    48, "Activities and intents", "Activity lifecycle", "Fragments", "RecyclerView",
                    "Drawables and styles", "Material Design", "Services", "WorkManager",
                    "Notifications", "Room database", "Navigation", "Runtime permissions"),
            new Course("Information Security", "IS",
                    "Firewalls, cryptography and secure networks.",
                    40, "Firewalls and IDS", "Cryptography basics", "Public key infrastructure",
                    "Access control", "Malware analysis", "Network security", "Web security",
                    "Risk management"),
            new Course("Operating Systems", "OS",
                    "Processes, scheduling, memory and file systems. Paging, TLB, deadlocks and disk scheduling with worked examples from past papers.",
                    38, "Paging and TLB", "Deadlock avoidance", "CPU scheduling",
                    "Process synchronization", "Virtual memory", "File systems", "Threads",
                    "Disk scheduling"),
            new Course("SE FYP-I", "FYP",
                    "Proposal, scope and requirements of the final year project.",
                    14, "Proposal writing", "Requirement gathering", "Literature review",
                    "Scope and feasibility"),
            new Course("Technical Writing", "TW",
                    "Reports, abstracts, citations and proposal formats for engineering students, with a writing task every week.",
                    26, "Report structure", "Writing abstracts", "Citations and references",
                    "Proposal formats"),
            new Course("Software Quality", "SQ",
                    "Testing levels and quality metrics.",
                    34, "Testing levels", "Test case design", "Code reviews", "Quality metrics",
                    "CMMI and ISO", "Defect tracking")
    );
}
