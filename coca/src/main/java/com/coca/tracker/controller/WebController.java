package com.coca.tracker.controller;



import java.time.LocalDateTime;

import java.time.format.DateTimeFormatter;

import java.util.*;

import org.springframework.web.bind.annotation.*;



@RestController

@RequestMapping("/api")

@CrossOrigin(origins = "*")

public class WebController {



    // Database Simulasi di RAM (In-Memory)

    private static Map<String, Map<String, String>> userMap = new HashMap<>(); // username -> {password, name}

    private static Map<String, Map<String, Object>> eventMap = new HashMap<>(); // eventCode -> Data Event



    // Formatter Waktu untuk Log & Pengumuman

    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM, HH:mm");



    @PostMapping("/register")

    public Map<String, String> register(@RequestParam String username, @RequestParam String password, @RequestParam String name) {

        Map<String, String> response = new HashMap<>();

        if (userMap.containsKey(username)) {

            response.put("status", "error");

            response.put("message", "Username sudah digunakan!");

            return response;

        }

        

        Map<String, String> userData = new HashMap<>();

        userData.put("password", password);

        userData.put("name", name);

        userMap.put(username, userData);



        response.put("status", "success");

        return response;

    }



    @PostMapping("/login")

    public Map<String, String> login(@RequestParam String username, @RequestParam String password) {

        Map<String, String> response = new HashMap<>();

        if (userMap.containsKey(username) && userMap.get(username).get("password").equals(password)) {

            response.put("status", "success");

            response.put("username", username);

            response.put("name", userMap.get(username).get("name"));

        } else {

            response.put("status", "error");

            response.put("message", "Username atau password salah!");

        }

        return response;

    }



    @PostMapping("/create-event")

    public Map<String, Object> createEvent(@RequestParam String eventName, @RequestParam String creator) {

        Map<String, Object> response = new HashMap<>();

        

        // Generate kode event unik secara acak (Contoh: EVT-X7A2)

        String eventCode = "EVT-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase();



        Map<String, Object> eventData = new HashMap<>();

        eventData.put("name", eventName);

        eventData.put("code", eventCode);

        

        // Buat list divisi bawaan secara otomatis

        List<String> divisions = new ArrayList<>(Arrays.asList("Ketua", "Divisi Logistik", "Divisi Acara", "Divisi Hubungan Luar"));

        eventData.put("divisions", divisions);

        

        // Tempat penampungan tugas, pengumuman, dan log aktivitas

        eventData.put("tasks", new ArrayList<Map<String, Object>>());

        eventData.put("announcements", new ArrayList<Map<String, Object>>());

        

        List<Map<String, String>> logs = new ArrayList<>();

        Map<String, String> initialLog = new HashMap<>();

        initialLog.put("at", LocalDateTime.now().format(formatter));

        initialLog.put("by", "Sistem");

        initialLog.put("text", "Wadah event \"" + eventName + "\" resmi dibuat oleh " + creator);

        logs.add(initialLog);

        eventData.put("logs", logs);



        eventMap.put(eventCode, eventData);



        response.put("status", "success");

        response.put("code", eventCode);

        return response;

    }



    @PostMapping("/get-event")

    public Map<String, Object> getEvent(@RequestParam String eventCode) {

        Map<String, Object> response = new HashMap<>();

        if (!eventMap.containsKey(eventCode)) {

            response.put("status", "error");

            response.put("message", "Event tidak ditemukan!");

            return response;

        }

        

        Map<String, Object> eventData = eventMap.get(eventCode);

        response.put("status", "success");

        response.put("name", eventData.get("name"));

        response.put("divisions", eventData.get("divisions"));

        response.put("tasks", eventData.get("tasks"));

        response.put("announcements", eventData.get("announcements"));

        response.put("logs", eventData.get("logs"));

        return response;

    }



    @PostMapping("/join-event")

    public Map<String, Object> joinEvent(@RequestParam String eventCode, @RequestParam String username, @RequestParam String division) {

        Map<String, Object> response = new HashMap<>();

        if (!eventMap.containsKey(eventCode)) {

            response.put("status", "error");

            response.put("message", "Kode event tidak valid!");

            return response;

        }



        // Catat log gabungnya panitia baru ke workspace

        Map<String, Object> eventData = eventMap.get(eventCode);

        List<Map<String, String>> logs = (List<Map<String, String>>) eventData.get("logs");

        

        Map<String, String> joinLog = new HashMap<>();

        joinLog.put("at", LocalDateTime.now().format(formatter));

        joinLog.put("by", username);

        joinLog.put("text", "Bergabung ke dalam koordinasi di ruang " + division);

        logs.add(0, joinLog); // Taruh di paling atas



        response.put("status", "success");

        response.put("code", eventCode);

        return response;

    }



    @PostMapping("/add-division")

    public Map<String, Object> addDivision(@RequestParam String eventCode, @RequestParam String divisionName, 

                                          @RequestParam String username, @RequestParam String division) {

        Map<String, Object> response = new HashMap<>();

        if (!eventMap.containsKey(eventCode)) {

            response.put("status", "error");

            response.put("message", "Event tidak ditemukan!");

            return response;

        }



        Map<String, Object> eventData = eventMap.get(eventCode);

        List<String> divisions = (List<String>) eventData.get("divisions");



        // Cek duplikasi nama divisi

        if (divisions.contains(divisionName)) {

            response.put("status", "error");

            response.put("message", "Divisi tersebut sudah ada!");

            return response;

        }



        // Tambah divisi baru ke daftar koordinasi

        divisions.add(divisionName);



        // Catat aktivitas ke log ruangan

        List<Map<String, String>> logs = (List<Map<String, String>>) eventData.get("logs");

        Map<String, String> divLog = new HashMap<>();

        divLog.put("at", LocalDateTime.now().format(formatter));

        divLog.put("by", username);

        divLog.put("text", "Menambahkan divisi baru: \"" + divisionName + "\"");

        logs.add(0, divLog);



        response.put("status", "success");

        return response;

    }



    @PostMapping("/add-task")

    public Map<String, Object> addTask(@RequestParam String eventCode, @RequestParam String username, 

                                       @RequestParam String division, @RequestParam String title, 

                                       @RequestParam String targetDivision, @RequestParam String deadline) {

        Map<String, Object> response = new HashMap<>();

        Map<String, Object> eventData = eventMap.get(eventCode);

        

        List<Map<String, Object>> tasks = (List<Map<String, Object>>) eventData.get("tasks");

        

        Map<String, Object> newTask = new HashMap<>();

        newTask.put("id", tasks.size() + 1);

        newTask.put("title", title);

        newTask.put("division", targetDivision);

        newTask.put("isCompleted", false);

        newTask.put("alert", "⏳ Menunggu Eksekusi");



        tasks.add(newTask);



        // Catat log

        List<Map<String, String>> logs = (List<Map<String, String>>) eventData.get("logs");

        Map<String, String> taskLog = new HashMap<>();

        taskLog.put("at", LocalDateTime.now().format(formatter));

        taskLog.put("by", username);

        taskLog.put("text", "Membuat tugas baru '" + title + "' untuk " + targetDivision);

        logs.add(0, taskLog);



        response.put("status", "success");

        return response;

    }



    @PostMapping("/toggle-task")

    public Map<String, Object> toggleTask(@RequestParam String eventCode, @RequestParam String username, 

                                          @RequestParam String division, @RequestParam int taskId) {

        Map<String, Object> response = new HashMap<>();

        Map<String, Object> eventData = eventMap.get(eventCode);

        List<Map<String, Object>> tasks = (List<Map<String, Object>>) eventData.get("tasks");



        for (Map<String, Object> t : tasks) {

            if ((int) t.get("id") == taskId) {

                boolean currentStatus = (boolean) t.get("isCompleted");

                t.put("isCompleted", !currentStatus);

                t.put("alert", !currentStatus ? "✅ Selesai Tuntas" : "⏳ Menunggu Eksekusi");



                // Catat log perubahan status progress

                List<Map<String, String>> logs = (List<Map<String, String>>) eventData.get("logs");

                Map<String, String> toggleLog = new HashMap<>();

                toggleLog.put("at", LocalDateTime.now().format(formatter));

                toggleLog.put("by", username);

                toggleLog.put("text", (!currentStatus ? "Menyelesaikan" : "Membuka kembali") + " tugas '" + t.get("title") + "'");

                logs.add(0, toggleLog);

                break;

            }

        }



        response.put("status", "success");

        return response;

    }



    @PostMapping("/add-announcement")

    public Map<String, Object> addAnnouncement(@RequestParam String eventCode, @RequestParam String username, 

                                               @RequestParam String division, @RequestParam String text) {

        Map<String, Object> response = new HashMap<>();

        Map<String, Object> eventData = eventMap.get(eventCode);

        List<Map<String, Object>> announcements = (List<Map<String, Object>>) eventData.get("announcements");



        Map<String, Object> newAnn = new HashMap<>();

        newAnn.put("by", username + " (" + division + ")");

        newAnn.put("at", LocalDateTime.now().format(formatter));

        newAnn.put("text", text);

        announcements.add(0, newAnn); // Taruh yang paling baru di atas



        response.put("status", "success");

        return response;

    }

} 

