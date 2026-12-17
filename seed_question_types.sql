-- 新增题型测试数据：判断题 ×8、简答题 ×8，并同步知识点关联表
UPDATE question SET questionType='简答题' WHERE ocrText LIKE 'TCP 建立连接需要%';
UPDATE question SET questionType='简答题' WHERE ocrText LIKE '关系模式中每个属性%';

-- 判断题
INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '栈是一种先进先出（FIFO）的线性结构。', '判断题', '错误', '栈只允许在栈顶插入和删除元素，后进先出（LIFO）；先进先出的是队列。', '栈和队列', '数据结构', 2, 2.5, 0, 0, 1796140800000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '线程是 CPU 调度的基本单位，进程是资源分配的基本单位。', '判断题', '正确', '进程拥有独立的地址空间和资源，是资源分配的基本单位；线程共享进程资源，只拥有少量私有上下文，是 CPU 调度的基本单位。', '进程与线程', '操作系统', 3, 2.5, 0, 0, 1796227200000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', 'UDP 是面向无连接的传输层协议，不保证数据可靠送达。', '判断题', '正确', 'UDP 无需建立连接，不进行确认重传和排序，首部仅 8 字节，因此不保证可靠交付，但开销小、时延低。', '传输层,UDP', '计算机网络', 2, 2.5, 0, 0, 1796140800000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '事务的隔离级别越高，数据库的并发性能通常越好。', '判断题', '错误', '隔离级别越高，需要更多的锁或版本控制，冲突和等待增加，并发性能通常越低；隔离性与并发性需要权衡。', '事务ACID', '数据库原理', 4, 2.6, 6, 2, 1797782400000, '学习中', strftime('%s','now')*1000 - 86400000*3, strftime('%s','now')*1000 - 86400000*3);

INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', 'Cache 与主存之间的地址映射由硬件完成，对程序员透明。', '判断题', '正确', 'Cache 的地址映射、替换和写回策略全部由硬件自动完成，程序员不需要显式管理，因此是透明的。', '存储系统,Cache', '计算机组成原理', 3, 2.5, 0, 0, 1796313600000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '软件测试的目的是证明程序没有错误。', '判断题', '错误', '测试只能证明错误的存在，不能证明错误不存在。测试的目的是尽可能多地发现程序中的错误，并验证软件是否满足需求。', '软件测试', '软件工程导论', 2, 2.5, 0, 0, 1796140800000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', 'Java 中 String 对象是不可变的，修改字符串内容会创建新的对象。', '判断题', '正确', 'String 被声明为 final 且内部字符数组不可修改，任何修改都会生成新的 String 对象；频繁拼接应使用 StringBuilder。', 'String,面向对象', 'Java程序设计', 3, 2.6, 6, 2, 1797782400000, '学习中', strftime('%s','now')*1000 - 86400000*5, strftime('%s','now')*1000 - 86400000*2);

INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '编译过程中，语法分析在词法分析之前进行。', '判断题', '错误', '编译的前端顺序是词法分析→语法分析→语义分析：词法分析先把字符流切分成记号流，语法分析再在此基础上构造语法树。', '编译过程', '编译原理', 3, 2.5, 0, 0, 1796227200000, '新题', strftime('%s','now')*1000, 0);

-- 简答题
INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '简述栈和队列的区别，并各举一个典型应用场景。', '简答题', '栈是先进后出（LIFO），只允许在栈顶插入和删除；队列是先进先出（FIFO），队尾入队、队头出队。应用：栈——函数调用栈、括号匹配、表达式求值；队列——打印任务排队、图的广度优先遍历、消息队列。', '从操作位置、进出顺序、应用场景三个角度对比，关键是“栈只在一端操作，队列在两端操作”。', '栈和队列,线性表', '数据结构', 3, 2.5, 0, 0, 1796140800000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '什么是虚拟内存？简述其主要作用。', '简答题', '虚拟内存是操作系统基于程序局部性原理，借助页表把磁盘空间映射为进程可用的连续地址空间，并在需要时按需调入页面。作用：① 让程序拥有比物理内存更大的地址空间；② 实现进程隔离与内存保护；③ 提高内存利用率，支持多道程序并发。', '答题要点：定义（页表映射 + 按需调入）+ 三个作用；可补充请求分页、缺页中断等机制。', '内存管理,虚拟内存', '操作系统', 4, 2.6, 6, 2, 1797782400000, '学习中', strftime('%s','now')*1000 - 86400000*4, strftime('%s','now')*1000 - 86400000*1);

INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '简述 TCP 与 UDP 的主要区别。', '简答题', 'TCP 面向连接、提供可靠传输（确认重传、按序交付）、面向字节流、首部至少 20 字节，适合文件传输和网页浏览；UDP 无连接、不可靠、面向报文、首部仅 8 字节、开销小速度快，适合音视频通话和 DNS 查询。', '可从连接性、可靠性、数据形式、首部开销、典型应用五个维度对比。', '传输层,TCP,UDP', '计算机网络', 3, 2.5, 0, 0, 1796227200000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '简述事务的四个特性（ACID）。', '简答题', '原子性：事务中的操作要么全部执行，要么全部不执行；一致性：事务前后数据库都处于一致状态；隔离性：并发事务之间互不干扰；持久性：事务提交后修改永久保存。', '四个特性分别对应“全做或全不做”“数据合法”“互不干扰”“永久保存”，可举例转账说明原子性。', '事务ACID', '数据库原理', 3, 2.5, 0, 0, 1796313600000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '简述 RISC 与 CISC 的主要区别。', '简答题', 'RISC 指令数量少、格式规整、长度固定，大多数指令单周期完成，多用寄存器和流水线，控制器以硬布线为主；CISC 指令数量多、长度可变、寻址方式丰富，部分指令执行周期长，控制器以微程序为主。', '从指令系统、指令格式、执行周期、控制方式四方面对比，并说明 RISC 更利于流水线。', '指令系统,RISC', '计算机组成原理', 4, 2.5, 0, 0, 1796140800000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '简述软件生命周期的三个时期及各阶段的主要任务。', '简答题', '① 软件定义：问题定义、可行性研究、需求分析；② 软件开发：概要设计、详细设计、编码与单元测试、集成测试与验收；③ 运行维护：改正性、适应性、完善性和预防性维护。', '按“定义—开发—维护”三时期展开，每个时期列出阶段名称即可得分。', '软件生命周期', '软件工程导论', 2, 2.5, 0, 0, 1796227200000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '简述 Java 中接口与抽象类的区别。', '简答题', '抽象类用 abstract class 声明，可以有构造方法、成员变量和具体方法，只能单继承；接口用 interface 声明，变量默认 public static final，方法默认 public abstract（Java 8 后可有 default/static 方法），一个类可以实现多个接口。抽象类表示“是什么”，接口表示“能做什么”。', '从声明方式、成员变量、方法实现、继承/实现数量、设计含义五方面对比。', '面向对象,接口', 'Java程序设计', 3, 2.6, 6, 2, 1797782400000, '学习中', strftime('%s','now')*1000 - 86400000*6, strftime('%s','now')*1000 - 86400000*6);

INSERT INTO question(imagePath, ocrText, questionType, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '简述编译器的工作过程各阶段及其任务。', '简答题', '词法分析：把源程序的字符流切分成记号流；语法分析：按文法构造语法树；语义分析：检查类型、作用域等语义错误；中间代码生成：生成三地址码等中间表示；代码优化：改进中间代码以提高效率；目标代码生成：生成目标机器代码。', '按六个阶段顺序作答，前三个阶段常合称编译前端。', '编译过程', '编译原理', 4, 2.5, 0, 0, 1796313600000, '新题', strftime('%s','now')*1000, 0);

-- 同步知识点表与关联表（与应用内逻辑一致）
WITH RECURSIVE split(id, kp, rest) AS (
    SELECT id, '', knowledgePoints || ',' FROM question
    UNION ALL
    SELECT id, TRIM(SUBSTR(rest, 1, INSTR(rest, ',') - 1)), SUBSTR(rest, INSTR(rest, ',') + 1)
    FROM split WHERE rest <> ''
)
INSERT OR IGNORE INTO knowledge_point(name)
SELECT DISTINCT kp FROM split WHERE kp <> '';

WITH RECURSIVE split(id, kp, rest) AS (
    SELECT id, '', knowledgePoints || ',' FROM question
    UNION ALL
    SELECT id, TRIM(SUBSTR(rest, 1, INSTR(rest, ',') - 1)), SUBSTR(rest, INSTR(rest, ',') + 1)
    FROM split WHERE rest <> ''
)
INSERT OR IGNORE INTO question_kp(questionId, kpId)
SELECT DISTINCT s.id, kp.id FROM split s
JOIN knowledge_point kp ON kp.name = s.kp
WHERE s.kp <> '';
