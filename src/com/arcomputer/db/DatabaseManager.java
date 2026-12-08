package com.arcomputer.db;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Manages SQLite connectivity, schema initialization, and sample educational seed data.
 */
public final class DatabaseManager {

    private static final String DEFAULT_DB_PATH = "data/ar_computer_explorer.db";
    private static String jdbcUrl = "jdbc:sqlite:" + DEFAULT_DB_PATH;
    private static boolean initialized = false;

    private DatabaseManager() {
    }

    public static synchronized void configureDatabasePath(String path) {
        jdbcUrl = "jdbc:sqlite:" + path;
        initialized = false;
    }

    public static synchronized Connection getConnection() throws SQLException {
        if (!initialized) {
            initialize();
        }
        return DriverManager.getConnection(jdbcUrl);
    }

    public static synchronized void initialize() throws SQLException {
        if (initialized) {
            return;
        }
        File dataDir = new File("data");
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite JDBC driver not found on classpath.", e);
        }

        try (Connection conn = DriverManager.getConnection(jdbcUrl)) {
            createSchema(conn);
            seedIfEmpty(conn);
        }
        initialized = true;
    }

    private static void createSchema(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS hardware_components (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    comp_key TEXT UNIQUE NOT NULL,
                    name TEXT NOT NULL,
                    category TEXT NOT NULL,
                    short_label TEXT NOT NULL,
                    definition TEXT NOT NULL,
                    beginner_summary TEXT NOT NULL,
                    main_purpose TEXT NOT NULL,
                    how_it_works TEXT NOT NULL,
                    specifications TEXT NOT NULL,
                    advanced_specifications TEXT NOT NULL,
                    real_world_applications TEXT NOT NULL,
                    advantages TEXT NOT NULL,
                    related_components TEXT NOT NULL,
                    accent_color TEXT NOT NULL,
                    model_file TEXT NOT NULL,
                    explode_x REAL NOT NULL,
                    explode_y REAL NOT NULL,
                    explode_z REAL NOT NULL,
                    assembly_step INTEGER NOT NULL
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS quiz_questions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    q_type TEXT NOT NULL,
                    difficulty TEXT NOT NULL,
                    target_key TEXT NOT NULL,
                    question_text TEXT NOT NULL,
                    opt_a TEXT NOT NULL,
                    opt_b TEXT NOT NULL,
                    opt_c TEXT NOT NULL,
                    opt_d TEXT NOT NULL,
                    correct_idx INTEGER NOT NULL,
                    explanation TEXT NOT NULL
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS quiz_results (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    player_name TEXT NOT NULL,
                    quiz_mode TEXT NOT NULL,
                    difficulty TEXT NOT NULL,
                    score INTEGER NOT NULL,
                    total_questions INTEGER NOT NULL,
                    time_seconds INTEGER NOT NULL,
                    played_at TEXT NOT NULL DEFAULT (datetime('now','localtime'))
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS learning_progress (
                    comp_key TEXT PRIMARY KEY,
                    explored_3d INTEGER NOT NULL DEFAULT 0,
                    viewed_ar INTEGER NOT NULL DEFAULT 0,
                    studied_notes INTEGER NOT NULL DEFAULT 0,
                    mastered INTEGER NOT NULL DEFAULT 0,
                    last_updated TEXT NOT NULL DEFAULT (datetime('now','localtime'))
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS assembly_records (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    student_name TEXT NOT NULL,
                    steps_completed INTEGER NOT NULL,
                    mistakes INTEGER NOT NULL,
                    duration_seconds INTEGER NOT NULL,
                    completed_at TEXT NOT NULL DEFAULT (datetime('now','localtime'))
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS glossary_terms (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    term TEXT UNIQUE NOT NULL,
                    category TEXT NOT NULL,
                    definition TEXT NOT NULL,
                    example TEXT NOT NULL
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS achievements (
                    code TEXT PRIMARY KEY,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    unlocked INTEGER NOT NULL DEFAULT 0,
                    unlocked_at TEXT
                )
            """);
        }
    }

    private static void seedIfEmpty(Connection conn) throws SQLException {
        if (getCount(conn, "hardware_components") == 0) {
            seedHardware(conn);
        }
        if (getCount(conn, "quiz_questions") == 0) {
            seedQuizQuestions(conn);
        }
        if (getCount(conn, "glossary_terms") == 0) {
            seedGlossary(conn);
        }
        if (getCount(conn, "achievements") == 0) {
            seedAchievements(conn);
        }
        ensureLearningProgressRows(conn);
    }

    private static int getCount(Connection conn, String table) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static void ensureLearningProgressRows(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT OR IGNORE INTO learning_progress(comp_key) SELECT comp_key FROM hardware_components")) {
            ps.executeUpdate();
        }
    }

    private static void seedHardware(Connection conn) throws SQLException {
        String sql = """
            INSERT INTO hardware_components(
                comp_key, name, category, short_label, definition, beginner_summary,
                main_purpose, how_it_works, specifications, advanced_specifications,
                real_world_applications, advantages, related_components,
                accent_color, model_file, explode_x, explode_y, explode_z, assembly_step
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
        """;
        Object[][] rows = {
            {"motherboard", "Motherboard (ATX Mainboard)", "System Backbone", "MOBO",
             "The main printed circuit board (PCB) inside a computer that physically connects and lets every component talk to one another.",
             "Think of the motherboard as the city road network and nervous system of the PC—everything plugs into it to share power and data.",
             "Distributes regulated electrical power and provides high-speed data highways (buses) between the CPU, RAM, GPU, storage, and I/O ports.",
             "Copper trace layers etched inside fiberglass route clock signals, PCIe lanes, memory channels, and USB data managed by the onboard Chipset (PCH) and VRM power delivery.",
             "Form Factor: ATX (305 x 244 mm)\nSocket: LGA 1700 / AM5\nRAM Slots: 4x DDR5 DIMM\nExpansion: PCIe 5.0 x16 + M.2 NVMe",
             "12+2 Phase 70A DrMOS VRM, 6-layer low-loss PCB, Dual-channel DDR5-6400+, PCIe 5.0 x16 (128 GB/s bidirectional), 2.5GbE LAN, Wi-Fi 6E & BIOS Flashback.",
             "Desktop workstations, gaming PCs, servers, embedded industrial controllers, and classroom computer labs.",
             "Centralized modular upgrades, standardized ATX mounting, integrated audio/networking, and built-in diagnostic LEDs.",
             "CPU, RAM, GPU, SSD, SMPS, CMOS Battery", "#00E5FF", "assets/models/motherboard.obj",
             0.0f, -0.55f, 0.0f, 1},

            {"cpu", "CPU (Central Processing Unit)", "Core Processing", "CPU",
             "The primary silicon microprocessor chip that fetches, decodes, and executes program instructions.",
             "The brain of the computer—every click, calculation, and app instruction passes through the CPU cores.",
             "Performs arithmetic, logic, branching, and system coordination for the operating system and applications.",
             "Follows the Fetch-Decode-Execute cycle across multiple cores: the Control Unit pulls instructions from L1/L2/L3 cache, the ALU computes math/logic, and registers store immediate results at billions of cycles per second (GHz).",
             "Cores / Threads: 8 to 24 Cores\nClock Speed: 3.5 – 5.8 GHz\nCache: 32 MB L3 Smart Cache\nSocket: LGA / PGA",
             "7nm/4nm FinFET lithography, out-of-order superscalar pipeline, AVX-512 / SIMD vector units, integrated memory controller (IMC), 65W–125W TDP.",
             "Operating system execution, software compilation, database transactions, spreadsheets, and everyday multitasking.",
             "Ultra-low latency sequential logic, massive multi-core multitasking, and hardware virtualization support.",
             "Motherboard, Heat Sink, CPU Cooling Fan, RAM", "#FF9100", "assets/models/cpu.obj",
             0.0f, 0.75f, 0.0f, 2},

            {"ram", "RAM (Random Access Memory)", "Volatile Memory", "RAM",
             "High-speed temporary working memory that holds active programs and data currently being used by the CPU.",
             "Like a clean desk next to the CPU—the bigger and faster the desk, the more apps you can keep open smoothly.",
             "Eliminates slow disk bottlenecks by giving the CPU nanosecond-level read/write access to active files and OS code.",
             "Stores each bit in microscopic capacitor-transistor cells (DRAM) organized in banks and rows; memory controllers refresh charges thousands of times per second while data stays present only when powered on.",
             "Capacity: 16 GB – 64 GB\nType: DDR5 / DDR4 DIMM\nSpeed: 4800 – 6400 MT/s\nVoltage: 1.1V – 1.35V",
             "Dual-channel 128-bit bus width, on-die ECC (DDR5), CAS latency CL30–CL40, XMP/EXPO timing profiles, 288-pin gold-plated edge connector.",
             "Running web browsers with many tabs, 3D rendering, video editing timelines, virtual machines, and modern games.",
             "Orders of magnitude faster than SSDs/HDDs, easily upgradable via snap-in DIMM latches, supports dual-channel bandwidth.",
             "CPU, Motherboard", "#00E676", "assets/models/ram.obj",
             1.25f, 0.95f, 0.0f, 4},

            {"gpu", "GPU (Graphics Processing Unit)", "Parallel Graphics", "GPU",
             "A dedicated add-in expansion card engineered with thousands of tiny cores to render 3D graphics and parallel math.",
             "The visual powerhouse—it turns 3D geometry and pixels into smooth video frames and accelerates AI workloads.",
             "Renders real-time 3D scenes, textures, lighting, and high-resolution displays while accelerating parallel compute tasks.",
             "Receives vertex/shader commands over PCIe x16, runs thousands of shader ALUs simultaneously on dedicated high-bandwidth VRAM, and outputs frames via DisplayPort/HDMI while dual fans cool the heatsink.",
             "VRAM: 8 GB – 24 GB GDDR6\nInterface: PCIe 4.0/5.0 x16\nOutputs: HDMI 2.1, DisplayPort\nPower: 150W – 350W",
             "Thousands of CUDA/Stream processors, hardware Ray Tracing (RT) cores, Tensor AI cores, 256-bit GDDR6X memory bus, vapor-chamber fin array.",
             "3D CAD & Blender modeling, gaming, AI/deep learning training, 4K/8K video editing, and AR visualization.",
             "Unmatched parallel throughput for pixels and matrices, offloads heavy rendering from the CPU, drives multi-monitor setups.",
             "Motherboard, SMPS, CPU", "#7C4DFF", "assets/models/gpu.obj",
             0.0f, 1.15f, 1.55f, 5},

            {"ssd", "SSD (Solid State Drive)", "Flash Storage", "SSD",
             "A non-volatile storage drive using NAND flash memory chips instead of spinning magnetic disks.",
             "Super-fast digital storage with zero moving parts—makes your computer boot in seconds!",
             "Permanently stores the operating system, apps, and user files even when the computer is switched off.",
             "A flash controller chip writes electrical charges into floating-gate / charge-trap NAND cells over high-speed NVMe PCIe lanes or SATA cables, with wear-leveling to maximize lifespan.",
             "Capacity: 512 GB – 4 TB\nForm Factor: M.2 2280 / 2.5-inch\nRead Speed: 3,500 – 7,400 MB/s\nMoving Parts: None",
             "PCIe Gen4 x4 NVMe 2.0 protocol, 3D TLC/QLC NAND flash, DRAM cache buffer, AES-256 hardware encryption, >600 TBW endurance.",
             "Fast OS boot drives, game loading, laptop storage, database servers, and portable rugged drives.",
             "Silent operation, shock resistant, up to 30x faster than mechanical HDDs, compact M.2 gumstick footprint.",
             "Motherboard, HDD, SMPS", "#18FFFF", "assets/models/ssd.obj",
             -1.15f, 0.85f, 1.05f, 6},

            {"hdd", "HDD (Hard Disk Drive)", "Magnetic Storage", "HDD",
             "A traditional high-capacity electromechanical storage device that stores data magnetically on spinning platters.",
             "A miniature high-precision record player for digital data—great for storing huge libraries affordably.",
             "Provides economical bulk long-term storage for backups, movies, archives, and large datasets.",
             "A spindle motor spins aluminum/glass platters at 5,400–7,200 RPM while a voice-coil actuator arm positions magnetic read/write heads nanometers above the surface.",
             "Capacity: 1 TB – 20 TB\nSpeed: 7,200 RPM (~160 MB/s)\nInterface: SATA III (6 Gbps)\nSize: 3.5-inch",
             "PMR/CMR perpendicular magnetic recording, 256 MB DRAM cache, NCQ command queuing, dual-stage actuator, SMART health telemetry.",
             "NAS media servers, CCTV recording, cold backups, bulk file archives, and budget mass storage.",
             "Lowest cost per terabyte, proven longevity for sequential archival writes, huge single-drive capacities.",
             "Motherboard, SMPS, SSD", "#FFD740", "assets/models/hdd.obj",
             -1.85f, 0.25f, -0.65f, 0},

            {"smps", "SMPS (Power Supply Unit)", "Power Conversion", "SMPS",
             "Switched-Mode Power Supply that converts high-voltage AC wall electricity into clean, regulated DC voltages.",
             "The heart that pumps safe electrical power—turning wall AC power into steady +12V, +5V, and +3.3V lines.",
             "Protects sensitive silicon chips from surges while delivering stable power to the motherboard, CPU, GPU, and drives.",
             "Rectifies incoming 110–240V AC to high-voltage DC, switches it at high frequency through a transformer, and filters it through capacitors and inductors with feedback regulation.",
             "Wattage: 550W – 1000W\nEfficiency: 80 PLUS Gold\nRails: +12V, +5V, +3.3V\nConnectors: 24-pin ATX, 8-pin EPS, PCIe",
             "Active PFC (>0.99), LLC resonant topology, DC-to-DC secondary regulation, OVP/UVP/OCP/SCP/OTP protections, fully modular cables.",
             "Every desktop PC, workstations, servers, lab benches, and industrial rack systems.",
             "High conversion efficiency (>90%), prevents voltage ripple damage, active cooling fan keeps thermals safe.",
             "Motherboard, GPU, HDD, SSD", "#FF5252", "assets/models/smps.obj",
             -1.95f, -0.45f, -1.45f, 7},

            {"cooling_fan", "CPU Cooling Fan", "Active Cooling", "FAN",
             "A motorized axial fan that forces cool air across the heatsink fins to carry away processor heat.",
             "The computer's breeze-maker—spinning blades push hot air away from the CPU so it never overheats.",
             "Maintains safe CPU operating temperatures under heavy workloads so the processor won't thermal-throttle.",
             "A brushless DC motor spins curved aerodynamic blades based on a 4-pin PWM speed signal from the motherboard temperature sensor.",
             "Size: 120 mm\nSpeed: 600 – 2,000 RPM\nConnector: 4-Pin PWM\nNoise: ~24 dBA",
             "Fluid dynamic bearing (FDB), pulse-width modulation (PWM) duty cycle control, high static-pressure blade geometry, 50,000+ hr MTBF.",
             "CPU air coolers, PC case intake/exhaust airflow, server racks, and power supply cooling.",
             "Low cost, easy replacement, automatic speed ramping when temperatures rise, quiet at idle.",
             "Heat Sink, CPU, Motherboard", "#40C4FF", "assets/models/cooling_fan.obj",
             0.0f, 1.85f, 0.0f, 3},

            {"heatsink", "Heat Sink (Thermal Fin Stack)", "Passive Cooling", "HEATSINK",
             "A high-conductivity metal fin assembly that absorbs heat from the CPU and radiates it into moving air.",
             "A metal radiator made of aluminum fins and copper heat pipes that soaks heat right off the CPU.",
             "Expands thermal surface area dramatically so airflow from the cooling fan can rapidly dissipate CPU heat.",
             "Thermal paste fills microscopic gaps between the CPU IHS and copper base; heat travels up phase-change copper heat pipes into dozens of thin aluminum fins.",
             "Material: Aluminum Fins + Copper Pipes\nHeatpipes: 4x 6mm Copper\nTDP Rating: Up to 180W\nMount: Spring-screw bracket",
             "Direct-touch sintered copper heat pipes (vapor-condensation cycle), stamped aluminum fin array, nickel-plated cold plate.",
             "Desktop CPUs, GPU coolers, motherboard VRM blocks, and power electronics.",
             "Zero moving parts on the heatsink itself, high thermal conductivity, silent passive buffer against sudden heat spikes.",
             "CPU, CPU Cooling Fan, Motherboard", "#FFB74D", "assets/models/heatsink.obj",
             0.0f, 1.35f, 0.0f, 0},

            {"cmos_battery", "CMOS Battery (CR2032 Coin Cell)", "Backup Power", "CMOS",
             "A 3-volt lithium coin-cell battery mounted on the motherboard to keep BIOS settings and the system clock alive.",
             "A tiny watch-style battery on the motherboard that helps the PC remember the date, time, and BIOS settings even when unplugged.",
             "Powers the Real-Time Clock (RTC) and CMOS SRAM configuration memory when the main wall power is off.",
             "Provides steady micro-amp 3V DC power to the chipset's RTC oscillator crystal and non-volatile configuration latch circuit for 3–5 years.",
             "Type: CR2032 Lithium\nVoltage: 3.0 Volts DC\nCapacity: ~225 mAh\nLifespan: 3 – 5 Years",
             "Lithium manganese dioxide (Li-MnO2) chemistry, snap-fit spring retention socket on motherboard, low self-discharge (<1%/year).",
             "Desktop motherboards, servers, industrial controllers, and embedded BIOS boards.",
             "Inexpensive, tool-free replacement, prevents BIOS reset and clock drift during power outages.",
             "Motherboard", "#E0E0E0", "assets/models/cmos_battery.obj",
             0.95f, 0.55f, 1.15f, 0}
        };

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Object[] r : rows) {
                for (int i = 0; i < r.length; i++) {
                    ps.setObject(i + 1, r[i]);
                }
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void seedQuizQuestions(Connection conn) throws SQLException {
        String sql = """
            INSERT INTO quiz_questions(
                q_type, difficulty, target_key, question_text,
                opt_a, opt_b, opt_c, opt_d, correct_idx, explanation
            ) VALUES (?,?,?,?,?,?,?,?,?,?)
        """;

        Object[][] qs = {
            // IDENTIFY (3D)
            {"IDENTIFY", "BEGINNER", "cpu", "Inspect the rotating 3D model. Which core hardware component is this?",
             "CPU (Central Processing Unit)", "CMOS Battery", "Solid State Drive (SSD)", "Power Supply (SMPS)", 0,
             "The CPU is the square silicon processor with a metal Integrated Heat Spreader (IHS) and gold contact pads."},
            {"IDENTIFY", "BEGINNER", "ram", "Look closely at the 3D module with gold pins and a center notch. What is it?",
             "GPU Graphics Card", "RAM Memory Module", "M.2 NVMe SSD", "Heat Sink", 1,
             "RAM DIMMs are long vertical memory sticks with heatspreaders and keyed gold edge contacts."},
            {"IDENTIFY", "BEGINNER", "gpu", "Identify this dual-fan expansion card with a PCIe connector and display ports.",
             "SMPS Power Supply", "Motherboard", "GPU (Graphics Card)", "Hard Disk Drive (HDD)", 2,
             "A dedicated GPU combines a cooling shroud, dual fans, copper heatpipes, and a PCIe x16 edge connector."},
            {"IDENTIFY", "INTERMEDIATE", "cmos_battery", "Which small silver circular component on the motherboard is shown in 3D?",
             "CPU Capacitor", "CMOS Battery (CR2032)", "BIOS Speaker", "M.2 Screw", 1,
             "The CR2032 3V coin cell sits inside a circular retention socket to keep the RTC clock and BIOS settings alive."},
            {"IDENTIFY", "INTERMEDIATE", "heatsink", "Identify this finned aluminum and copper-pipe thermal assembly.",
             "Heat Sink", "SMPS Transformer", "HDD Actuator", "RAM Heatsink", 0,
             "A tower Heat Sink conducts heat through copper pipes into stacked aluminum fins for rapid dissipation."},
            {"IDENTIFY", "EXPERT", "smps", "Identify this enclosed metal power unit with perforated grille and multi-pin cable looms.",
             "3.5-inch HDD Enclosure", "SMPS (Switched-Mode Power Supply)", "Liquid Cooler Pump", "Optical Drive", 1,
             "The SMPS converts AC wall mains into regulated +12V, +5V, and +3.3V DC rails."},

            // MATCH (Function)
            {"MATCH", "BEGINNER", "ram", "Match the function: 'Temporarily stores active programs & data for instant CPU access, losing data when powered off.'",
             "HDD", "SSD", "RAM", "CMOS Battery", 2,
             "RAM is volatile working memory—ultra-fast while powered on, cleared when turned off."},
            {"MATCH", "BEGINNER", "smps", "Match the function: 'Converts high-voltage AC wall electricity into safe +12V, +5V, and +3.3V DC power.'",
             "Motherboard VRM", "SMPS (Power Supply)", "CPU Cooling Fan", "GPU", 1,
             "The SMPS converts wall AC power into regulated DC power rails for every PC component."},
            {"MATCH", "INTERMEDIATE", "cmos_battery", "Match the function: 'Keeps the computer system clock and BIOS settings intact even when unplugged.'",
             "CMOS Battery", "SSD Flash Chip", "RAM Capacitor", "Heat Sink", 0,
             "The 3V CR2032 CMOS battery powers the Real-Time Clock and BIOS configuration memory."},
            {"MATCH", "INTERMEDIATE", "gpu", "Match the function: 'Executes thousands of parallel shader calculations to render 3D scenes & AI tensors.'",
             "CPU", "Chipset", "GPU", "SSD Controller", 2,
             "GPUs are massively parallel processors built for rendering pixels, triangles, and matrix math."},
            {"MATCH", "EXPERT", "heatsink", "Match the function: 'Uses phase-change copper heat pipes and thin aluminum fins to maximize thermal surface area.'",
             "CPU Cooling Fan", "Heat Sink", "SMPS", "HDD Spindle", 1,
             "Heat sinks passively spread thermal energy across large surface areas so airflow can carry it away."},

            // FIND_ON_BOARD (click directly on 3D motherboard!)
            {"FIND_ON_BOARD", "BEGINNER", "cpu", "Click directly on the CPU (Processor) installed in the center socket of the 3D Motherboard!",
             "CPU", "RAM", "GPU", "CMOS Battery", 0,
             "The CPU sits inside the main square socket near the upper center of the ATX motherboard."},
            {"FIND_ON_BOARD", "BEGINNER", "ram", "Locate and click on the vertical RAM memory sticks next to the CPU socket on the 3D Motherboard.",
             "RAM", "SSD", "GPU", "CPU", 0,
             "DIMM RAM modules sit vertically right beside the CPU socket for shortest memory trace length."},
            {"FIND_ON_BOARD", "INTERMEDIATE", "gpu", "Click on the large Graphics Card (GPU) plugged into the horizontal PCIe x16 expansion slot.",
             "GPU", "SMPS", "SSD", "Heat Sink", 0,
             "The GPU mounts horizontally into the primary PCIe x16 slot in the lower half of the motherboard."},
            {"FIND_ON_BOARD", "INTERMEDIATE", "cmos_battery", "Find and click the round silver CMOS Battery on the 3D Motherboard!",
             "CMOS Battery", "CPU", "SSD", "Cooling Fan", 0,
             "The CR2032 CMOS battery sits near the lower-right chipset/PCIe area of the board."},
            {"FIND_ON_BOARD", "EXPERT", "ssd", "Click the slim M.2 Solid State Drive (SSD) mounted onto the motherboard PCB!",
             "SSD", "HDD", "RAM", "SMPS", 0,
             "The M.2 NVMe SSD lies flat between the CPU socket and primary PCIe expansion slots."},

            // MCQ
            {"MCQ", "BEGINNER", "ssd", "Which storage device has NO moving mechanical parts and boots an OS much faster?",
             "HDD (Hard Disk Drive)", "SSD (Solid State Drive)", "Floppy Drive", "Optical DVD", 1,
             "SSDs use solid-state NAND flash chips with zero spinning platters, delivering vastly lower access latency."},
            {"MCQ", "BEGINNER", "motherboard", "What is the main printed circuit board that interconnects the CPU, RAM, GPU, and storage?",
             "Heat Sink", "Motherboard", "SMPS", "CMOS Cell", 1,
             "The motherboard acts as the central electrical and data backbone linking all internal subsystems."},
            {"MCQ", "INTERMEDIATE", "cooling_fan", "Why do modern CPU cooling fans use a 4-pin PWM connector instead of 2 pins?",
             "To carry display video", "To allow dynamic motherboard speed control based on temperature", "To power the SSD", "To charge the CMOS battery", 1,
             "Pulse-Width Modulation (PWM) lets the motherboard smoothly adjust RPM as CPU temperature changes."},
            {"MCQ", "EXPERT", "cpu", "Which CPU instruction cycle repeats billions of times per second?",
             "Erase-Format-Reboot", "Fetch-Decode-Execute", "Compress-Encrypt-Transmit", "Render-Rasterize-Swap", 1,
             "Every processor core continuously Fetches instructions, Decodes opcodes, and Executes operations."},
            {"MCQ", "EXPERT", "ram", "Why does DDR5 RAM use two channels on a motherboard for optimal bandwidth?",
             "To double the memory bus width and parallel data throughput", "To store files permanently", "To cool the GPU", "To replace the SMPS", 0,
             "Dual-channel memory runs two independent 64-bit/sub-channel paths simultaneously, nearly doubling peak bandwidth."},

            // ASSEMBLY_CHALLENGE
            {"ASSEMBLY_CHALLENGE", "BEGINNER", "cpu", "Assembly Challenge: After placing the Motherboard, what MUST be installed into the socket before mounting the cooling fan?",
             "GPU Graphics Card", "CPU (Processor)", "SMPS Power Supply", "HDD", 1,
             "You must seat the CPU into the motherboard socket and lock the retention lever before attaching thermal cooling."},
            {"ASSEMBLY_CHALLENGE", "INTERMEDIATE", "cooling_fan", "Assembly Challenge: A student installed the CPU and immediately powered on without a cooler. What happens?",
             "RAM runs faster", "CPU rapidly overheats and thermal-throttles or shuts down", "SSD loses files", "CMOS battery explodes", 1,
             "Without a heatsink and cooling fan, modern CPUs hit 100°C within seconds and trigger thermal protection."},
            {"ASSEMBLY_CHALLENGE", "INTERMEDIATE", "ram", "Assembly Challenge: Why should you push RAM modules firmly until both side latches click?",
             "To prevent loose contact causing no-POST boot errors", "To spin the HDD faster", "To format the SSD", "To convert AC to DC", 0,
             "Unseated RAM pins prevent memory initialization during POST, resulting in beep codes or no display."},
            {"ASSEMBLY_CHALLENGE", "EXPERT", "smps", "Assembly Challenge: What is the final internal step to energize the motherboard, CPU, GPU, and SSD?",
             "Remove CMOS Battery", "Connect the SMPS 24-pin ATX, 8-pin EPS, and PCIe power cables", "Unplug the Cooling Fan", "Rotate the Heat Sink", 1,
             "Connecting the SMPS power rails supplies regulated DC electricity across every installed subsystem."}
        };

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Object[] q : qs) {
                for (int i = 0; i < q.length; i++) {
                    ps.setObject(i + 1, q[i]);
                }
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void seedGlossary(Connection conn) throws SQLException {
        String sql = "INSERT INTO glossary_terms(term, category, definition, example) VALUES (?,?,?,?)";
        Object[][] terms = {
            {"BIOS / UEFI", "Firmware", "Low-level firmware stored on the motherboard that initializes hardware at boot before loading the OS.", "Pressing DEL or F2 during startup opens the UEFI setup screen."},
            {"POST (Power-On Self-Test)", "Diagnostics", "Quick automated hardware check run by the motherboard immediately after pressing the power button.", "Diagnostic LEDs lighting up for CPU, DRAM, VGA, and BOOT."},
            {"PCIe (Peripheral Component Interconnect Express)", "Bus / Interface", "High-speed serial expansion bus used for graphics cards and NVMe SSDs.", "A PCIe 4.0 x16 slot feeds data to a modern GPU."},
            {"Clock Speed (GHz)", "Performance", "Number of billion electrical cycles a processor completes each second.", "A 4.5 GHz CPU ticks 4.5 billion times per second."},
            {"L1 / L2 / L3 Cache", "Memory", "Ultra-fast SRAM memory built right inside the CPU chip to minimize waits for main RAM.", "32 MB of shared L3 cache speeds up gaming and compilation."},
            {"VRAM (Video RAM)", "Graphics", "High-bandwidth memory soldered onto the GPU to hold 3D textures, shaders, and framebuffers.", "8 GB GDDR6 VRAM stores game textures at 1440p."},
            {"Thermal Paste (TIM)", "Cooling", "Heat-conductive compound placed between CPU and heatsink to eliminate microscopic air gaps.", "A pea-sized dot spreads thinly under heatsink pressure."},
            {"VRM (Voltage Regulator Module)", "Power", "Bank of chokes and MOSFETs around the CPU socket that steps 12V down to ~1.2V.", "Heatsinks cover motherboard VRMs to keep power delivery cool."},
            {"DIMM (Dual In-line Memory Module)", "Memory", "Standard rectangular circuit board format for desktop RAM sticks.", "Desktop DDR5 uses 288-pin DIMMs."},
            {"NVMe (Non-Volatile Memory Express)", "Storage", "Modern storage protocol built specifically for flash SSDs over PCIe lanes.", "M.2 NVMe drives exceed 5,000 MB/s read speeds."},
            {"SATA (Serial ATA)", "Storage", "Legacy cable interface connecting 2.5-inch SSDs and 3.5-inch HDDs up to 600 MB/s.", "L-shaped SATA data cables link HDDs to the motherboard."},
            {"Form Factor (ATX / mATX / ITX)", "Standard", "Standardized physical dimensions and screw hole layout for motherboards and PC cases.", "Full ATX measures 305 x 244 mm with 7 expansion slots."},
            {"PWM (Pulse-Width Modulation)", "Cooling", "Rapid on/off voltage pulsing used to smoothly regulate cooling fan RPM.", "4-pin CPU fans adjust speed silently via PWM."},
            {"TDP (Thermal Design Power)", "Thermals", "Maximum heat (in Watts) a cooling solution is expected to dissipate under load.", "A 65W CPU pairs easily with a compact air cooler."},
            {"RTC (Real-Time Clock)", "Motherboard", "Low-power hardware clock chip kept ticking by the CR2032 CMOS battery.", "Keeps accurate date/time even when the PC is unplugged."},
            {"Volatile vs Non-Volatile", "Memory", "Volatile memory (RAM) loses contents without power; non-volatile (SSD/HDD) retains data permanently.", "Saving a document copies it from volatile RAM to non-volatile SSD."}
        };
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Object[] t : terms) {
                ps.setString(1, (String) t[0]);
                ps.setString(2, (String) t[1]);
                ps.setString(3, (String) t[2]);
                ps.setString(4, (String) t[3]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void seedAchievements(Connection conn) throws SQLException {
        String sql = "INSERT INTO achievements(code, title, description, unlocked) VALUES (?,?,?,0)";
        Object[][] badges = {
            {"FIRST_EXPLORE", "Hardware Initiate", "Inspect your first 3D hardware component in detail."},
            {"AR_PIONEER", "AR Pioneer", "Activate the AR Camera Experience and view a component in AR."},
            {"MASTER_BUILDER", "Master PC Builder", "Complete the 7-step Virtual Computer Assembly simulation."},
            {"ZERO_MISTAKES", "Zero-Mistake Technician", "Complete Virtual Assembly with zero incorrect placements."},
            {"SCHOLAR_ALL", "Hardware Scholar", "Explore and study all 10 hardware components."},
            {"QUIZ_ACE", "AR Quiz Ace", "Score 80% or higher on any AR Quiz challenge."}
        };
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Object[] b : badges) {
                ps.setString(1, (String) b[0]);
                ps.setString(2, (String) b[1]);
                ps.setString(3, (String) b[2]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
