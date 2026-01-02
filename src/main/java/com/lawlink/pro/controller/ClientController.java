package com.lawlink.pro.controller;

import com.lawlink.pro.entity.Client;
import com.lawlink.pro.mapper.ClientMapper;
import com.lawlink.pro.config.SecurityConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/client")
public class ClientController {

    @Autowired
    private ClientMapper clientMapper;

    @GetMapping("/my")
    public Client myClient() {
        Long userId = SecurityConfig.getCurrentUserId();  // 调用静态方法
        return clientMapper.selectByUserId(userId);
    }

    @GetMapping("/list")
    public List<Client> list() {
        return clientMapper.selectAll();
    }

    @GetMapping("/{id}")
    public Client get(@PathVariable Long id) {
        return clientMapper.selectById(id);
    }

    @PostMapping
    public String add(@RequestBody Client client) {
        clientMapper.insert(client);
        return "success";
    }

    @PutMapping
    public String update(@RequestBody Client client) {
        clientMapper.update(client);
        return "success";
    }

    @DeleteMapping("/{id}")
    public String delete(@PathVariable Long id) {
        clientMapper.deleteById(id);
        return "success";
    }
}