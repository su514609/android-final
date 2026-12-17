INSERT OR IGNORE INTO subject(name, createdAt) VALUES('数据结构', strftime('%s','now')*1000);
INSERT OR IGNORE INTO subject(name, createdAt) VALUES('操作系统', strftime('%s','now')*1000);
INSERT OR IGNORE INTO subject(name, createdAt) VALUES('计算机网络', strftime('%s','now')*1000);
INSERT OR IGNORE INTO subject(name, createdAt) VALUES('数据库原理', strftime('%s','now')*1000);
INSERT OR IGNORE INTO subject(name, createdAt) VALUES('软件工程导论', strftime('%s','now')*1000);
INSERT OR IGNORE INTO subject(name, createdAt) VALUES('Java程序设计', strftime('%s','now')*1000);
INSERT OR IGNORE INTO subject(name, createdAt) VALUES('编译原理', strftime('%s','now')*1000);
INSERT OR IGNORE INTO subject(name, createdAt) VALUES('计算机组成原理', strftime('%s','now')*1000);

INSERT INTO question(imagePath, ocrText, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '栈和队列的共同点是（ ）
A. 都是先进先出
B. 都是先进后出
C. 只允许在端点处插入和删除元素
D. 没有共同点', 'C', '栈和队列都是操作受限的线性表：栈只允许在栈顶插入删除，队列只允许在队尾插入、队头删除，二者都只允许在端点处操作。', '栈和队列,线性表', '数据结构', 3, 2.5, 0, 0, 1796140800000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '某二叉树的前序遍历为 ABCDEF，中序遍历为 CBAEDF，则该二叉树的后序遍历是（ ）', 'CBEFDA', '由前序 A 为根，中序分左右子树 CB 与 EDF；左子树前序 BC 中序 CB 得 B 为根、C 为左孩子；右子树前序 DEF 中序 EDF 得 D 为根、E 为左孩子、F 为右孩子。后序遍历为 CBEFDA。', '二叉树遍历', '数据结构', 4, 2.5, 0, 0, 1796227200000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '死锁产生的四个必要条件不包括（ ）
A. 互斥条件
B. 请求与保持条件
C. 非抢占条件
D. 资源充足条件', 'D', '死锁的四个必要条件是：互斥、请求与保持、非抢占（不可剥夺）、循环等待。资源充足不会导致死锁。', '死锁,进程同步', '操作系统', 3, 2.5, 0, 0, 1796140800000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '下列关于进程和线程的说法，错误的是（ ）
A. 线程是 CPU 调度的基本单位
B. 进程是资源分配的基本单位
C. 同一进程内的线程共享进程的地址空间
D. 每个线程都拥有独立的地址空间', 'D', '线程共享所属进程的地址空间和资源，只有栈和寄存器等少量上下文是线程私有的。拥有独立地址空间的是进程。', '进程与线程', '操作系统', 3, 2.5, 0, 0, 1796227200000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', 'TCP 建立连接需要（ ）次握手，释放连接需要（ ）次挥手', '3,4', 'TCP 通过三次握手建立连接，保证双方收发能力正常；通过四次挥手释放连接，因为 TCP 是全双工的，两个方向需分别关闭。', 'TCP三次握手,四次挥手', '计算机网络', 2, 2.5, 0, 0, 1796140800000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', 'OSI 参考模型中，网络层的主要功能是（ ）
A. 路由选择与分组转发
B. 差错控制
C. 建立会话
D. 数据加密', 'A', '网络层负责路由选择和分组转发；差错控制属于数据链路层，会话管理属于会话层，加密属于表示层。', 'OSI参考模型', '计算机网络', 3, 2.5, 0, 0, 1796313600000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '关系模式中每个属性都不可再分，则满足第（ ）范式', '第一范式(1NF)', '第一范式要求关系的每个属性都是不可再分的原子值；在此基础上消除部分依赖满足 2NF，消除传递依赖满足 3NF。', '数据库范式', '数据库原理', 2, 2.5, 0, 0, 1796140800000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '事务的原子性是指（ ）
A. 事务中的操作要么全部执行，要么全部不执行
B. 事务执行结果永久保存
C. 并发事务互不干扰
D. 事务不能破坏数据库约束', 'A', '原子性：事务是一个不可分割的工作单位，要么全做要么全不做；持久性对应 B，隔离性对应 C，一致性对应 D。', '事务ACID', '数据库原理', 3, 2.5, 0, 0, 1796227200000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', 'Java 中方法重写（Override）发生在（ ）
A. 同一个类内部
B. 父类与子类之间
C. 接口内部
D. 任意两个类之间', 'B', '方法重写是子类对父类同名同参方法提供新的实现，发生在父子类之间；同类中同名不同参叫重载。', '面向对象,多态', 'Java程序设计', 2, 2.5, 0, 0, 1796140800000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '编译器中，词法分析器的输出是（ ）
A. 语法分析树
B. 中间代码
C. 记号（Token）流
D. 目标代码', 'C', '词法分析扫描源程序字符流，输出记号流供语法分析使用；语法树是语法分析的结果，中间代码和目标代码是更靠后的阶段产物。', '词法分析', '编译原理', 3, 2.5, 0, 0, 1796313600000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', '软件工程中，瀑布模型的主要缺点是（ ）
A. 阶段划分不清晰
B. 难以适应需求变化
C. 不产生文档
D. 无法保证质量', 'B', '瀑布模型按阶段顺序推进，文档齐全、阶段清晰，但需求一旦变化就要回退重做，难以适应需求变更。', '软件过程模型', '软件工程导论', 2, 2.5, 0, 0, 1796140800000, '新题', strftime('%s','now')*1000, 0);

INSERT INTO question(imagePath, ocrText, answer, analysis, knowledgePoints, subject, difficulty, easeFactor, interval, repetitions, dueDate, status, createdAt, lastReviewedAt)
VALUES('', 'CPU 中用于指示下一条指令地址的寄存器是（ ）
A. 指令寄存器 IR
B. 程序计数器 PC
C. 累加器 ACC
D. 状态寄存器 PSW', 'B', '程序计数器 PC 存放即将执行的下一条指令的地址；指令寄存器 IR 存放当前正在执行的指令。', 'CPU组成,寄存器', '计算机组成原理', 3, 2.5, 0, 0, 1796227200000, '新题', strftime('%s','now')*1000, 0);
