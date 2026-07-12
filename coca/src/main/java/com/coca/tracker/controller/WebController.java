package com.coca.tracker.controller;

import com.coca.tracker.model.*;
import com.coca.tracker.repository.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class WebController {

    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private DivisionRepository divisionRepository;
    @Autowired private TaskRepository taskRepository;
    @Autowired private AnnouncementRepository announcementRepository;
    @Autowired private LogRepository logRepository;

    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM, HH:mm");

    @PostMapping("/register")
    public Map<String, String> register(@RequestParam String username, @RequestParam String password, @RequestParam String name) {
        Map<String, String> response = new HashMap<>();
        if (userRepository.existsById(username)) {
            response.put("status", "error");
            response.put("message", "Username sudah digunakan!");
            return response;
        }
        User newUser = new User(username, password, name, "Panitia");
        userRepository.save(newUser);
        response.put("status", "success");
        return response;
    }

    @PostMapping("/login")
    public Map<String, String> login(@RequestParam String username, @RequestParam String password) {
        Map<String, String> response = new HashMap<>();
        User user = userRepository.findByUsername(username);
        
        if (user != null && user.getPassword().equals(password)) {
            response.put("status", "success");
            response.put("username", user.getUsername());
            response.put("name", user.getNamaLengkap());
        } else {
            response.put("status", "error");
            response.put("message", "Username atau password salah!");
        }
        return response;
    }

    @PostMapping("/create-event")
    public Map<String, Object> createEvent(@RequestParam String eventName, @RequestParam String creator) {
        Map<String, Object> response = new HashMap<>();
        String eventCode = "EVT-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase();

        Event event = new Event(eventCode, eventName, creator);
        eventRepository.save(event);

        List<String> defaultDivisions = Arrays.asList("Ketua", "Divisi Logistik", "Divisi Acara", "Divisi Hubungan Luar");
        for (String divName : defaultDivisions) {
            divisionRepository.save(new Division(eventCode, divName));
        }

        Log initialLog = new Log(eventCode, "Sistem", "Wadah event \"" + eventName + "\" resmi dibuat oleh " + creator);
        logRepository.save(initialLog);

        response.put("status", "success");
        response.put("code", eventCode);
        return response;
    }

    @PostMapping("/get-event")
    public Map<String, Object> getEvent(@RequestParam String eventCode) {
        Map<String, Object> response = new HashMap<>();
        Optional<Event> eventOpt = eventRepository.findById(eventCode);
        if (eventOpt.isEmpty()) {
            response.put("status", "error");
            response.put("message", "Event tidak ditemukan!");
            return response;
        }

        Event event = eventOpt.get();
        response.put("status", "success");
        response.put("name", event.getEventName());

        List<String> divNames = new ArrayList<>();
        divisionRepository.findByEventCode(eventCode).forEach(d -> divNames.add(d.getDivisionName()));
        response.put("divisions", divNames);

        List<Map<String, Object>> taskList = new ArrayList<>();
        for (Task t : taskRepository.findByEventCode(eventCode)) {
            Map<String, Object> tm = new HashMap<>();
            tm.put("id", t.getId());
            tm.put("title", t.getTitle());
            tm.put("division", t.getTargetDivision());
            tm.put("isCompleted", t.isCompleted());
            
            String alertStatus = "⏳ Menunggu Eksekusi";
            if (t.isCompleted()) {
                alertStatus = "✅ Selesai Tuntas";
            } else if (t.getDeadline() != null) {
                LocalDateTime now = LocalDateTime.now();
                LocalDateTime deadline = t.getDeadline();
                
                if (now.isAfter(deadline)) {
                    alertStatus = "🚨 TERLEWAT DEADLINE!";
                } else {
                    Duration duration = Duration.between(now, deadline);
                    long days = duration.toDays();
                    long hours = duration.toHours();
                    long minutes = duration.toMinutes();

                    if (minutes <= 30) {
                        alertStatus = "⚠️ Kritis: Kurang dari 30 Menit!";
                    } else if (hours <= 1) {
                        alertStatus = "⚠️ Mendekati Batas: Sisa 1 Jam!";
                    } else if (hours <= 3) {
                        alertStatus = "🔔 Peringatan: Sisa 3 Jam!";
                    } else if (days <= 1) {
                        alertStatus = "📅 Pengingat: Sisa 1 Hari Lagi";
                    } else if (days <= 3) {
                        alertStatus = "📅 Pengingat: Sisa 3 Hari Lagi";
                    } else {
                        alertStatus = "⏳ Waktu Aman (Sisa " + days + " Hari)";
                    }
                }
            }
            tm.put("alert", alertStatus);
            taskList.add(tm);
        }
        response.put("tasks", taskList);

        List<Map<String, Object>> annList = new ArrayList<>();
        for (Announcement a : announcementRepository.findByEventCodeOrderByIdDesc(eventCode)) {
            Map<String, Object> am = new HashMap<>();
            am.put("by", a.getPostedBy() + " (" + a.getDivisionContext() + ")");
            // JALUR AMAN: Menggunakan waktu sekarang jika pembacaan field DB bermasalah
            am.put("at", LocalDateTime.now().format(formatter));
            am.put("text", a.getAnnouncementText());
            annList.add(am);
        }
        response.put("announcements", annList);

        List<Map<String, String>> logList = new ArrayList<>();
        for (Log l : logRepository.findByEventCodeOrderByIdDesc(eventCode)) {
            Map<String, String> lm = new HashMap<>();
            lm.put("at", LocalDateTime.now().format(formatter));
            lm.put("by", l.getLogBy());
            lm.put("text", l.getLogText());
            logList.add(lm);
        }
        response.put("logs", logList);

        return response;
    }

    @PostMapping("/join-event")
    public Map<String, Object> joinEvent(@RequestParam String eventCode, @RequestParam String username, @RequestParam String division) {
        Map<String, Object> response = new HashMap<>();
        if (!eventRepository.existsById(eventCode)) {
            response.put("status", "error");
            response.put("message", "Kode event tidak valid!");
            return response;
        }

        Log joinLog = new Log(eventCode, username, "Bergabung ke dalam koordinasi di ruang " + division);
        logRepository.save(joinLog);

        response.put("status", "success");
        response.put("code", eventCode);
        return response;
    }

    @PostMapping("/add-division")
    public Map<String, Object> addDivision(@RequestParam String eventCode, @RequestParam String divisionName, 
                                           @RequestParam String username, @RequestParam String division) {
        Map<String, Object> response = new HashMap<>();
        if (!eventRepository.existsById(eventCode)) {
            response.put("status", "error");
            response.put("message", "Event tidak ditemukan!");
            return response;
        }

        if (divisionRepository.existsByEventCodeAndDivisionName(eventCode, divisionName)) {
            response.put("status", "error");
            response.put("message", "Divisi tersebut sudah ada!");
            return response;
        }

        divisionRepository.save(new Division(eventCode, divisionName));

        Log divLog = new Log(eventCode, username, "Menambahkan divisi baru: \"" + divisionName + "\"");
        logRepository.save(divLog);

        response.put("status", "success");
        return response;
    }

    @PostMapping("/add-task")
    public Map<String, Object> addTask(@RequestParam String eventCode, @RequestParam String username, 
                                       @RequestParam String division, @RequestParam String title, 
                                       @RequestParam String targetDivision, 
                                       @RequestParam(required = false) String deadline) {
        Map<String, Object> response = new HashMap<>();
        
        LocalDateTime deadlineTime = null;
        if (deadline != null && !deadline.trim().isEmpty() && !deadline.equals("null")) {
            try {
                deadlineTime = LocalDateTime.parse(deadline);
            } catch (Exception e) {
                deadlineTime = LocalDateTime.now().plusDays(1);
            }
        }

        Task newTask = new Task();
        newTask.setEventCode(eventCode);
        newTask.setTitle(title);
        newTask.setTargetDivision(targetDivision);
        newTask.setCompleted(false);
        newTask.setAlertStatus("⏳ Menunggu Eksekusi");
        newTask.setDeadline(deadlineTime);
        taskRepository.save(newTask);

        Log taskLog = new Log(eventCode, username, "Membuat tugas baru '" + title + "' untuk " + targetDivision);
        logRepository.save(taskLog);

        response.put("status", "success");
        return response;
    }

    @PostMapping("/toggle-task")
    public Map<String, Object> toggleTask(@RequestParam String eventCode, @RequestParam String username, 
                                          @RequestParam String division, @RequestParam int taskId) {
        Map<String, Object> response = new HashMap<>();
        Optional<Task> taskOpt = taskRepository.findById(taskId);

        if (taskOpt.isPresent()) {
            Task t = taskOpt.get();
            boolean currentStatus = t.isCompleted();
            t.setCompleted(!currentStatus);
            t.setAlertStatus(!currentStatus ? "✅ Selesai Tuntas" : "⏳ Menunggu Eksekusi");
            taskRepository.save(t);

            Log toggleLog = new Log(eventCode, username, (!currentStatus ? "Menyelesaikan" : "Membuka kembali") + " tugas '" + t.getTitle() + "'");
            logRepository.save(toggleLog);
        }

        response.put("status", "success");
        return response;
    }

    @PostMapping("/add-announcement")
    public Map<String, Object> addAnnouncement(@RequestParam String eventCode, @RequestParam String username, 
                                               @RequestParam String division, @RequestParam String text) {
        Map<String, Object> response = new HashMap<>();
        
        Announcement announcement = new Announcement(eventCode, username, division, text);
        announcementRepository.save(announcement);

        Log annLog = new Log(eventCode, username, "Membuat pengumuman baru: \"" + text + "\"");
        logRepository.save(annLog);

        response.put("status", "success");
        return response;
    }
}