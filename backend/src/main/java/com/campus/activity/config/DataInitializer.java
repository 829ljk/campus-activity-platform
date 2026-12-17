package com.campus.activity.config;

import com.campus.activity.model.*;
import com.campus.activity.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import java.time.*;
import java.util.List;

@Component @RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {
    private final UserRepository users;
    private final ActivityRepository activities;
    private final BCryptPasswordEncoder encoder;

    @Override public void run(String... args) {
        if (!users.existsByUsername("demo")) {
            users.save(User.builder().username("demo").passwordHash(encoder.encode("123456"))
                    .name("演示同学").college("计算机学院").studentNo("20260001")
                    .email("demo@campus.edu.cn").bio("喜欢志愿服务与技术交流").build());
        }
        if (!users.existsByUsername("admin")) {
            users.save(User.builder().username("admin").passwordHash(encoder.encode("aDMIN@123456"))
                    .name("活动管理员").role("ADMIN").college("学生事务中心").build());
        }
        if (activities.count() > 0) return;
        LocalDate base = LocalDate.now();
        activities.saveAll(List.of(
            activity("校园春季音乐节","文艺","艺术学院",base.plusDays(6),"18:30","20:30","东区大礼堂","校学生会",600,"https://images.unsplash.com/photo-1501386761578-eac5c94b800a?auto=format&fit=crop&w=1200&q=80","乐队、合唱团与校园原创音乐人共同带来春季专场，现场设有互动点歌环节。"),
            activity("人工智能应用工作坊","科技","计算机学院",base.plusDays(3),"14:00","17:00","实验楼 A302","人工智能协会",80,"https://images.unsplash.com/photo-1518770660439-4636190af475?auto=format&fit=crop&w=1200&q=80","从提示词设计到简单智能体实践，适合具备基础编程经验的同学。请自带笔记本电脑。"),
            activity("图书馆志愿服务日","志愿服务","校团委",base.plusDays(9),"09:00","16:00","中心图书馆","青年志愿者协会",120,"https://images.unsplash.com/photo-1521587760476-6c12a4b040da?auto=format&fit=crop&w=1200&q=80","协助完成图书整理、读者引导和无障碍阅读区维护，服务时长可计入志愿时数。"),
            activity("三人篮球挑战赛","体育","体育学院",base.plusDays(12),"13:30","18:00","西区篮球场","校体育部",96,"https://images.unsplash.com/photo-1546519638-68e109498ffc?auto=format&fit=crop&w=1200&q=80","面向全校学生的三人制篮球赛。以队伍为单位报名，现场进行小组循环与淘汰赛。"),
            activity("就业简历门诊","就业","就业指导中心",base.plusDays(2),"13:00","17:30","大学生活动中心 201","就业指导中心",60,"https://images.unsplash.com/photo-1454165804606-c3d57bc86b40?auto=format&fit=crop&w=1200&q=80","企业导师提供一对一简历修改建议，每位同学约二十分钟，请提前准备电子版简历。"),
            activity("校园摄影漫步","社团","新闻传播学院",base.plusDays(16),"15:00","18:00","南门集合","摄影协会",50,"https://images.unsplash.com/photo-1452780212940-6f5c0d14d848?auto=format&fit=crop&w=1200&q=80","沿校园历史建筑与湖区完成主题拍摄，活动结束后组织作品分享与点评。"),
            activity("旧物循环市集","公益","后勤与环保协会",base.plusDays(20),"10:00","17:00","北区广场","环保协会",200,"https://images.unsplash.com/photo-1488459716781-31db52582fe9?auto=format&fit=crop&w=1200&q=80","闲置书籍、生活用品和原创手作交换活动，倡导循环使用和低碳校园生活。"),
            activity("数学建模经验分享","学术","理学院",base.plusDays(7),"19:00","21:00","理科楼报告厅","数学建模协会",180,"https://images.unsplash.com/photo-1509228468518-180dd4864904?auto=format&fit=crop&w=1200&q=80","往届获奖团队分享选题、建模、编程和论文写作经验，并现场解答备赛问题。"),
            activity("英语角秋季专场","交流","外国语学院",base.minusDays(4),"18:30","20:00","外语楼共享空间","英语协会",70,"https://images.unsplash.com/photo-1524178232363-1fb2b075b655?auto=format&fit=crop&w=1200&q=80","围绕校园文化与旅行主题开展小组交流，帮助参与者提升口语表达。"),
            activity("新生校园定向赛","体育","校学生会",base.minusDays(18),"08:30","12:00","主体育场","校学生会",300,"https://images.unsplash.com/photo-1530137073520-4ea6e2f10a48?auto=format&fit=crop&w=1200&q=80","通过任务打卡熟悉校园公共设施与历史文化，活动已圆满结束。")
        ));
    }

    private Activity activity(String title,String category,String college,LocalDate date,String start,String end,
                              String location,String organizer,int capacity,String image,String description) {
        return Activity.builder().title(title).category(category).college(college)
                .startTime(LocalDateTime.of(date, LocalTime.parse(start))).endTime(LocalDateTime.of(date, LocalTime.parse(end)))
                .location(location).organizer(organizer).capacity(capacity).image(image).description(description).build();
    }
}

