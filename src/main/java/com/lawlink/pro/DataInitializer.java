package com.lawlink.pro;

import com.lawlink.pro.entity.*;
import com.lawlink.pro.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ClientMapper clientMapper;

    @Autowired
    private CasesMapper casesMapper;

    @Autowired
    private ConsultationMapper consultationMapper;

    @Autowired
    private FileAttachmentMapper fileAttachmentMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        // 检查是否已有数据
        List<User> users = userMapper.selectAll();
        if (!users.isEmpty()) {
            System.out.println("数据库中已有数据，跳过初始化");
            return;
        }

        System.out.println("开始初始化测试数据...");

        // 创建用户
        User admin = new User();
        admin.setUsername("admin");
        admin.setPassword(passwordEncoder.encode("admin123"));
        admin.setRealName("管理员");
        admin.setRole("ADMIN");
        admin.setStatus(1);
        admin.setCreatedAt(LocalDateTime.now());
        admin.setUpdatedAt(LocalDateTime.now());
        userMapper.insertUser(admin);

        User lawyer1 = new User();
        lawyer1.setUsername("lawyer1");
        lawyer1.setPassword(passwordEncoder.encode("lawyer123"));
        lawyer1.setRealName("张律师");
        lawyer1.setPhone("13800138001");
        lawyer1.setRole("LAWYER");
        lawyer1.setStatus(1);
        lawyer1.setCreatedAt(LocalDateTime.now());
        lawyer1.setUpdatedAt(LocalDateTime.now());
        userMapper.insertUser(lawyer1);

        User lawyer2 = new User();
        lawyer2.setUsername("lawyer2");
        lawyer2.setPassword(passwordEncoder.encode("lawyer123"));
        lawyer2.setRealName("李律师");
        lawyer2.setPhone("13800138002");
        lawyer2.setRole("LAWYER");
        lawyer2.setStatus(1);
        lawyer2.setCreatedAt(LocalDateTime.now());
        lawyer2.setUpdatedAt(LocalDateTime.now());
        userMapper.insertUser(lawyer2);

        User client1 = new User();
        client1.setUsername("client1");
        client1.setPassword(passwordEncoder.encode("client123"));
        client1.setRealName("王客户");
        client1.setPhone("13800138003");
        client1.setRole("CLIENT");
        client1.setStatus(1);
        client1.setCreatedAt(LocalDateTime.now());
        client1.setUpdatedAt(LocalDateTime.now());
        userMapper.insertUser(client1);

        // 创建客户信息
        Client clientInfo1 = new Client();
        clientInfo1.setUserId(client1.getId());
        clientInfo1.setIdCard("110101199001011234");
        clientInfo1.setAddress("北京市朝阳区");
        clientMapper.insert(clientInfo1);

        // 创建案件
        Cases case1 = new Cases();
        case1.setCaseNo("CASE2024001");
        case1.setTitle("合同纠纷案件");
        case1.setType("合同纠纷");
        case1.setClientId(clientInfo1.getId());
        case1.setLawyerId(lawyer1.getId());
        case1.setStatus("PROCESSING");
        case1.setAmount(BigDecimal.valueOf(50000.0));
        case1.setDescription("甲乙双方合同纠纷，需要律师介入处理");
        case1.setCreatedAt(LocalDateTime.now());
        case1.setUpdatedAt(LocalDateTime.now());
        casesMapper.insert(case1);

        Cases case2 = new Cases();
        case2.setCaseNo("CASE2024002");
        case2.setTitle("劳动争议案件");
        case2.setType("劳动争议");
        case2.setClientId(clientInfo1.getId());
        case2.setLawyerId(lawyer2.getId());
        case2.setStatus("PENDING");
        case2.setAmount(BigDecimal.valueOf(30000.0));
        case2.setDescription("劳动合同纠纷，需要法律援助");
        case2.setCreatedAt(LocalDateTime.now());
        case2.setUpdatedAt(LocalDateTime.now());
        casesMapper.insert(case2);

        // 创建咨询会话
        Consultation consultation1 = new Consultation();
        consultation1.setClientUserId(client1.getId());
        consultation1.setLawyerId(lawyer1.getId());
        consultation1.setStatus("ONLINE");
        consultation1.setStartedAt(LocalDateTime.now());
        consultationMapper.insert(consultation1);

        System.out.println("测试数据初始化完成！");
        System.out.println("用户账号：");
        System.out.println("管理员：admin/admin123");
        System.out.println("律师1：lawyer1/lawyer123");
        System.out.println("律师2：lawyer2/lawyer123");
        System.out.println("客户：client1/client123");
    }
}
