package airport;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.ListCellRenderer;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.text.DefaultCaret;

/**
 * ASIA PACIFIC AIRPORT
 * Concurrent Operations Control Centre
 *
 * Complete visual dashboard.
 *
 * This class intentionally communicates with the simulation
 * through reflection so that the GUI remains compatible with
 * the existing simulation classes even if their getter names
 * differ slightly.
 */
public class AirportDashboard extends JFrame {

    private static final long serialVersionUID = 1L;

    // =========================================================
    // COLOUR SYSTEM
    // =========================================================

    private static final Color BG =
            new Color(20, 23, 27);

    private static final Color BG2 =
            new Color(29, 33, 38);

    private static final Color CARD =
            new Color(38, 43, 48);

    private static final Color CARD2 =
            new Color(48, 53, 58);

    private static final Color BORDER =
            new Color(83, 87, 89);

    private static final Color WHITE =
            new Color(246, 241, 230);

    private static final Color MUTED =
            new Color(184, 181, 171);

    private static final Color CYAN =
            new Color(235, 166, 75);

    private static final Color BLUE =
            new Color(197, 145, 89);

    private static final Color GREEN =
            new Color(139, 177, 132);

    private static final Color YELLOW =
            new Color(241, 191, 91);

    private static final Color ORANGE =
            new Color(226, 133, 76);

    private static final Color RED =
            new Color(220, 104, 93);

    private static final Color PURPLE =
            new Color(179, 151, 198);

    private static final Color LOG_BG =
            new Color(17, 19, 21);

    // =========================================================
    // MAIN COMPONENTS
    // =========================================================

    private JLabel scenarioLabel;
    private JLabel statusLabel;
    private JLabel elapsedLabel;

    private JLabel runwayValue;
    private JLabel groundValue;
    private JLabel truckValue;
    private JLabel queueValue;

    private JLabel planesValue;
    private JLabel passengersValue;
    private JLabel minWaitValue;
    private JLabel avgWaitValue;
    private JLabel maxWaitValue;
    private JLabel emergencyValue;
    private JLabel refuelValue;
    private JLabel utilizationValue;
    private JLabel sanityValue;

    private JLabel gate1Label;
    private JLabel gate2Label;
    private JLabel gate3Label;

    private JTextArea logArea;

    private JButton normalButton;
    private JButton congestionButton;

    private JComboBox<String> speedBox;

    private AircraftCard[] aircraftCards =
            new AircraftCard[6];

    private AirportMapPanel mapPanel;

    private RadarPanel radarPanel;

    // =========================================================
    // SIMULATION STATE
    // =========================================================

    private volatile Object controller;

    private volatile Object session;

    private volatile boolean running = false;

    private volatile boolean completed = false;

    private volatile long finalElapsedMs = 0;

    private volatile long startWallTime = 0;

    private Timer refreshTimer;

    private Timer animationTimer;

    // =========================================================
    // CONSTRUCTOR
    // =========================================================

    public AirportDashboard() {

        super(
            "Asia Pacific Airport | Concurrent Operations Control Centre"
        );

        setDefaultCloseOperation(
            JFrame.EXIT_ON_CLOSE
        );

        setMinimumSize(
            new Dimension(900, 650)
        );

        setSize(
            1180,
            900
        );

        setLocationRelativeTo(null);

        getContentPane().setBackground(BG);

        buildInterface();

        installLoggerBridge();

        startRefreshLoop();

        startAnimationLoop();

        SwingUtilities.invokeLater(() -> {

            setExtendedState(
                JFrame.MAXIMIZED_BOTH
            );

            updateDashboard();
        });
    }

    // =========================================================
    // COMPLETE INTERFACE
    // =========================================================

    private void buildInterface() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);

        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(BG);
        page.setBorder(new EmptyBorder(16, 16, 26, 16));

        JPanel top = new JPanel(new BorderLayout(0, 9));
        top.setOpaque(false);
        top.add(buildHeader(), BorderLayout.NORTH);
        top.add(buildResourceBar(), BorderLayout.SOUTH);
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        page.add(top);
        page.add(Box.createVerticalStrut(20));

        mapPanel = new AirportMapPanel();
        radarPanel = new RadarPanel();

        // Operations overview: radar and resource map share the first viewport.
        JPanel overview = new JPanel(new GridLayout(2, 1, 0, 14));
        overview.setOpaque(false);
        overview.setAlignmentX(Component.LEFT_ALIGNMENT);
        overview.add(createSection("01  /  AIRSPACE SURVEILLANCE", "RADAR SWEEP  •  LIVE AIRCRAFT CONTACTS", radarPanel, 245));
        overview.add(createSection("02  /  AIRSIDE MOVEMENT MAP", "RUNWAY 01/19  •  TAXIWAYS  •  TERMINAL  •  THREE GATES", createMapContainer(), 440));
        page.add(overview);
        page.add(Box.createVerticalStrut(16));
        page.add(createSection("03  /  FLEET & GATE OPERATIONS", "SIX AIRCRAFT  •  PASSENGER HANDLING  •  FUEL  •  LIVE PROGRESS", buildFleetPanel(), 205));
        page.add(Box.createVerticalStrut(16));
        page.add(createSection("04  /  LIVE CONCURRENCY EVENT STREAM", "TIMESTAMPED MESSAGES FROM THE SIMULATION THREADS", buildLogPanel(), 280));
        page.add(Box.createVerticalStrut(16));
        page.add(createSection("05  /  SIMULATION PERFORMANCE & SAFETY", "WAIT TIMES  •  RUNWAY UTILISATION  •  RESOURCE RELEASE VALIDATION", buildStatsPanel(), 115));

        JScrollPane scroll = new JScrollPane(page,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG);
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(12, 1));
        root.add(scroll, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel createSection(String heading, String subtitle, Component content, int preferredHeight) {
        JPanel section = new JPanel(new BorderLayout(0, 10));
        section.setBackground(new Color(13, 22, 34));
        section.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(42, 59, 76)),
                new EmptyBorder(13, 14, 14, 14)));
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(heading);
        title.setForeground(new Color(105, 197, 207));
        title.setFont(new Font("Segoe UI", Font.BOLD, 14));
        JLabel detail = new JLabel(subtitle);
        detail.setForeground(MUTED);
        detail.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        labels.add(title);
        labels.add(Box.createVerticalStrut(3));
        labels.add(detail);
        section.add(labels, BorderLayout.NORTH);
        JPanel accentRail = new JPanel();
        accentRail.setBackground(CYAN);
        accentRail.setPreferredSize(new Dimension(3, 1));
        accentRail.setMinimumSize(new Dimension(3, 1));
        section.add(accentRail, BorderLayout.WEST);
        if (content instanceof JComponent) {
            JComponent component = (JComponent) content;
            component.setMinimumSize(new Dimension(0, preferredHeight));
            component.setPreferredSize(new Dimension(0, preferredHeight));
        }
        section.add(content, BorderLayout.CENTER);
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, preferredHeight + 85));
        return section;
    }

    // =========================================================
    // HEADER
    // =========================================================

    private JPanel buildHeader() {

        GradientPanel header =
                new GradientPanel(
                    new Color(43, 42, 38),
                    new Color(67, 54, 40)
                );

        header.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                    BORDER
                ),
                new EmptyBorder(
                    16,
                    22,
                    16,
                    22
                )
            )
        );

        header.setLayout(
            new BorderLayout(
                20,
                0
            )
        );

        JPanel title =
                new JPanel();

        title.setOpaque(false);

        title.setLayout(
            new BoxLayout(
                title,
                BoxLayout.Y_AXIS
            )
        );

        JLabel brand =
                new JLabel(
                    "✈  ASIA PACIFIC AIRPORT"
                );

        brand.setForeground(WHITE);

        brand.setFont(
            new Font(
                "Segoe UI",
                Font.BOLD,
                30
            )
        );

        JLabel subtitle =
                new JLabel(
                    "CONCURRENT OPERATIONS CONTROL CENTRE  /  LIVE AIRSIDE MONITORING"
                );

        subtitle.setForeground(MUTED);

        subtitle.setFont(
            new Font(
                "Segoe UI",
                Font.BOLD,
                11
            )
        );

        subtitle.setBorder(
            new EmptyBorder(
                4,
                3,
                0,
                0
            )
        );

        title.add(brand);

        title.add(subtitle);

        header.add(
            title,
            BorderLayout.WEST
        );

        JPanel controls =
                new JPanel();

        controls.setOpaque(false);

        controls.setLayout(
            new BoxLayout(
                controls,
                BoxLayout.X_AXIS
            )
        );

        scenarioLabel =
                headerLabel(
                    "SCENARIO: STANDBY"
                );

        controls.add(
            scenarioLabel
        );

        controls.add(
            Box.createHorizontalStrut(15)
        );

        speedBox =
                new JComboBox<>(
                    new String[]{
                        "0.5x",
                        "1.0x",
                        "1.5x",
                        "2.0x"
                    }
                );

        speedBox.setSelectedItem(
            "1.0x"
        );

        speedBox.setPreferredSize(
            new Dimension(
                82,
                38
            )
        );

        speedBox.setForeground(WHITE);

        speedBox.setBackground(
            new Color(48, 53, 58)
        );

        speedBox.setFont(
            new Font(
                "Segoe UI",
                Font.BOLD,
                12
            )
        );

        speedBox.setRenderer(
            new DarkComboRenderer()
        );

        speedBox.setUI(
            new DarkComboUI()
        );

        speedBox.addActionListener(
            e -> applySpeed()
        );

        controls.add(
            speedBox
        );

        controls.add(
            Box.createHorizontalStrut(8)
        );

        normalButton =
                createButton(
                    "▶  NORMAL",
                    BLUE
                );

        congestionButton =
                createButton(
                    "⚠  CONGESTION",
                    ORANGE
                );

        normalButton.addActionListener(
            e ->
                startSimulation(
                    "NORMAL"
                )
        );

        congestionButton.addActionListener(
            e ->
                startSimulation(
                    "CONGESTION"
                )
        );

        controls.add(
            normalButton
        );

        controls.add(
            Box.createHorizontalStrut(8)
        );

        controls.add(
            congestionButton
        );

        controls.add(
            Box.createHorizontalStrut(16)
        );

        statusLabel =
                headerLabel(
                    "● READY"
                );

        statusLabel.setForeground(
            GREEN
        );

        controls.add(
            statusLabel
        );

        controls.add(
            Box.createHorizontalStrut(15)
        );

        elapsedLabel =
                headerLabel(
                    "00:00.0"
                );

        elapsedLabel.setForeground(
            CYAN
        );

        elapsedLabel.setFont(
            new Font(
                "Consolas",
                Font.BOLD,
                15
            )
        );

        controls.add(
            elapsedLabel
        );

        header.add(
            controls,
            BorderLayout.EAST
        );

        return header;
    }

    private JLabel headerLabel(
        String text
    ) {

        JLabel label =
                new JLabel(text);

        label.setForeground(
            MUTED
        );

        label.setFont(
            new Font(
                "Segoe UI",
                Font.BOLD,
                12
            )
        );

        return label;
    }

    // =========================================================
    // RESOURCE BAR
    // =========================================================

    private JPanel buildResourceBar() {

        JPanel panel =
                new JPanel(
                    new GridLayout(
                        1,
                        4,
                        8,
                        0
                    )
                );

        panel.setOpaque(false);

        panel.add(
            resourceCard(
                "RUNWAY 01 / 19",
                "✈",
                "FREE",
                BLUE
            )
        );

        panel.add(
            resourceCard(
                "GROUND CAPACITY",
                "▣",
                "0 / 3",
                CYAN
            )
        );

        panel.add(
            resourceCard(
                "REFUELLING TRUCK",
                "⛽",
                "AVAILABLE",
                GREEN
            )
        );

        panel.add(
            resourceCard(
                "ATC QUEUE",
                "◉",
                "0 WAITING",
                PURPLE
            )
        );

        return panel;
    }

    private JPanel resourceCard(
        String title,
        String icon,
        String value,
        Color accent
    ) {

        GradientPanel panel =
                new GradientPanel(
                    CARD,
                    new Color(
                        11,
                        20,
                        33
                    )
                );

        panel.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                    BORDER
                ),
                new EmptyBorder(
                    9,
                    14,
                    9,
                    14
                )
            )
        );

        panel.setLayout(
            new BorderLayout()
        );

        JLabel heading =
                new JLabel(
                    icon + "  " + title
                );

        heading.setForeground(MUTED);

        heading.setFont(
            new Font(
                "Segoe UI",
                Font.BOLD,
                10
            )
        );

        JLabel valueLabel =
                new JLabel(value);

        valueLabel.setForeground(
            accent
        );

        valueLabel.setFont(
            new Font(
                "Segoe UI",
                Font.BOLD,
                18
            )
        );

        panel.add(
            heading,
            BorderLayout.NORTH
        );

        panel.add(
            valueLabel,
            BorderLayout.CENTER
        );

        if (title.startsWith("RUNWAY")) {
            runwayValue = valueLabel;
        }

        if (title.startsWith("GROUND")) {
            groundValue = valueLabel;
        }

        if (title.startsWith("REFUELLING")) {
            truckValue = valueLabel;
        }

        if (title.startsWith("ATC")) {
            queueValue = valueLabel;
        }

        return panel;
    }

    // =========================================================
    // MAP CONTAINER
    // =========================================================

    private JPanel createMapContainer() {

        JPanel container =
                new JPanel(
                    new BorderLayout()
                );

        container.setBackground(
            new Color(
                5,
                13,
                22
            )
        );

        container.setBorder(BorderFactory.createLineBorder(BORDER));

        JPanel mapHeader =
                new JPanel(
                    new BorderLayout()
                );

        mapHeader.setBackground(
            new Color(
                8,
                18,
                30
            )
        );

        mapHeader.setBorder(
            new EmptyBorder(
                8,
                14,
                8,
                14
            )
        );

        JLabel title =
                new JLabel(
                    "LIVE AIRPORT OPERATIONS"
                );

        title.setForeground(WHITE);

        title.setFont(
            new Font(
                "Segoe UI",
                Font.BOLD,
                14
            )
        );

        JLabel info =
                new JLabel(
                    "ATC CONTROLLED AIRSPACE   •   RUNWAY 01/19   •   TERMINAL   •   GATES 1–3"
                );

        info.setForeground(MUTED);

        info.setFont(
            new Font(
                "Segoe UI",
                Font.BOLD,
                10
            )
        );

        mapHeader.add(
            title,
            BorderLayout.WEST
        );

        JPanel mapTelemetry = new JPanel(new BorderLayout(18, 0));
        mapTelemetry.setOpaque(false);
        JLabel liveSignal = new JLabel("● LIVE TELEMETRY  /  120 ms");
        liveSignal.setForeground(GREEN);
        liveSignal.setFont(new Font("Consolas", Font.BOLD, 10));
        mapTelemetry.add(liveSignal, BorderLayout.WEST);
        mapTelemetry.add(info, BorderLayout.EAST);
        mapHeader.add(mapTelemetry, BorderLayout.EAST);

        container.add(
            mapHeader,
            BorderLayout.NORTH
        );

        container.add(
            mapPanel,
            BorderLayout.CENTER
        );

        return container;
    }

    // =========================================================
    // FLEET
    // =========================================================

    private JPanel buildFleetPanel() {

        JPanel outer =
                new JPanel(
                    new BorderLayout(
                        0,
                        6
                    )
                );

        outer.setOpaque(false);

        JLabel heading =
                new JLabel(
                    "LIVE FLEET OPERATIONS"
                );

        heading.setForeground(WHITE);

        heading.setFont(
            new Font(
                "Segoe UI",
                Font.BOLD,
                13
            )
        );

        outer.add(
            heading,
            BorderLayout.NORTH
        );

        JPanel grid =
                new JPanel(
                    new GridLayout(
                        1,
                        6,
                        8,
                        0
                    )
                );

        grid.setOpaque(false);

        for (
            int i = 0;
            i < aircraftCards.length;
            i++
        ) {

            aircraftCards[i] =
                    new AircraftCard(
                        "AP-" +
                        String.format(
                            "%03d",
                            101 + i
                        )
                    );

            grid.add(
                aircraftCards[i]
            );
        }

        outer.add(
            grid,
            BorderLayout.CENTER
        );

        return outer;
    }

    // =========================================================
    // STATS
    // =========================================================

    private JPanel buildStatsPanel() {

        JPanel panel =
                new JPanel(
                    new GridLayout(
                        1,
                        9,
                        2,
                        0
                    )
                );

        panel.setBackground(BORDER);

        planesValue =
                addStat(
                    panel,
                    "PLANES",
                    "0",
                    WHITE
                );

        passengersValue =
                addStat(
                    panel,
                    "PASSENGERS",
                    "0",
                    CYAN
                );

        minWaitValue =
                addStat(
                    panel,
                    "MIN WAIT",
                    "0 ms",
                    WHITE
                );

        avgWaitValue =
                addStat(
                    panel,
                    "AVG WAIT",
                    "0 ms",
                    WHITE
                );

        maxWaitValue =
                addStat(
                    panel,
                    "MAX WAIT",
                    "0 ms",
                    WHITE
                );

        emergencyValue =
                addStat(
                    panel,
                    "EMERGENCIES",
                    "0",
                    RED
                );

        refuelValue =
                addStat(
                    panel,
                    "REFUELS",
                    "0",
                    GREEN
                );

        utilizationValue =
                addStat(
                    panel,
                    "RUNWAY USE",
                    "0.0%",
                    CYAN
                );

        sanityValue =
                addStat(
                    panel,
                    "SANITY",
                    "PENDING",
                    YELLOW
                );

        panel.setPreferredSize(
            new Dimension(
                100,
                62
            )
        );

        return panel;
    }

    private JLabel addStat(
        JPanel parent,
        String title,
        String value,
        Color color
    ) {

        JPanel cell =
                new JPanel(
                    new BorderLayout()
                );

        cell.setBackground(CARD);

        cell.setBorder(
            new EmptyBorder(
                6,
                9,
                5,
                9
            )
        );

        JLabel top =
                new JLabel(title);

        top.setForeground(MUTED);

        top.setFont(
            new Font(
                "Segoe UI",
                Font.BOLD,
                8
            )
        );

        JLabel bottom =
                new JLabel(value);

        bottom.setForeground(color);

        bottom.setFont(
            new Font(
                "Segoe UI",
                Font.BOLD,
                13
            )
        );

        cell.add(
            top,
            BorderLayout.NORTH
        );

        cell.add(
            bottom,
            BorderLayout.CENTER
        );

        parent.add(cell);

        return bottom;
    }

    // =========================================================
    // LOG
    // =========================================================

    private JPanel buildLogPanel() {

        JPanel panel =
                new JPanel(
                    new BorderLayout(
                        0,
                        5
                    )
                );

        panel.setOpaque(false);

        JLabel title =
                new JLabel(
                    "●  LIVE CONCURRENCY EVENT STREAM"
                );

        title.setForeground(CYAN);

        title.setFont(
            new Font(
                "Segoe UI",
                Font.BOLD,
                12
            )
        );

        panel.add(
            title,
            BorderLayout.NORTH
        );

        logArea =
                new JTextArea();

        logArea.setEditable(false);

        logArea.setLineWrap(false);

        logArea.setWrapStyleWord(false);

        logArea.setBackground(LOG_BG);

        logArea.setForeground(
            new Color(
                174,
                205,
                226
            )
        );

        logArea.setCaretColor(CYAN);

        logArea.setFont(
            new Font(
                "Consolas",
                Font.PLAIN,
                11
            )
        );

        logArea.setBorder(
            new EmptyBorder(
                9,
                12,
                9,
                12
            )
        );

        DefaultCaret caret =
                (DefaultCaret)
                logArea.getCaret();

        caret.setUpdatePolicy(
            DefaultCaret.ALWAYS_UPDATE
        );

        JScrollPane scroll =
                new JScrollPane(
                    logArea
                );

        scroll.setBorder(
            BorderFactory.createLineBorder(
                BORDER
            )
        );

        panel.add(
            scroll,
            BorderLayout.CENTER
        );

        return panel;
    }

    // =========================================================
    // START SIMULATION
    // =========================================================

    private synchronized void startSimulation(
        String scenario
    ) {

        if (running) {
            return;
        }

        running = true;

        completed = false;

        finalElapsedMs = 0;

        startWallTime =
                System.currentTimeMillis();

        controller = null;

        logArea.setText("");

        scenarioLabel.setText(
            "SCENARIO: " + scenario
        );

        statusLabel.setText(
            "● INITIALISING"
        );

        statusLabel.setForeground(
            YELLOW
        );

        elapsedLabel.setText(
            "00:00.0"
        );

        sanityValue.setText(
            "RUNNING"
        );

        sanityValue.setForeground(
            YELLOW
        );

        normalButton.setEnabled(false);

        congestionButton.setEnabled(false);

        resetCards();

        appendSystemMessage(
            "Starting " +
            scenario +
            " airport simulation..."
        );

        try {

            Object newSession =
                    createSimulationSession(
                        scenario
                    );

            session =
                    newSession;

            invokeNoArg(
                session,
                "start",
                "run"
            );

            Object immediateController =
                    invokeNoArg(
                        session,
                        "getController",
                        "controller"
                    );

            if (immediateController != null) {

                controller =
                        immediateController;
            }

            statusLabel.setText(
                "● SIMULATION RUNNING"
            );

            statusLabel.setForeground(
                GREEN
            );

        } catch (Exception ex) {

            running = false;

            completed = true;

            normalButton.setEnabled(true);

            congestionButton.setEnabled(true);

            statusLabel.setText(
                "● START ERROR"
            );

            statusLabel.setForeground(
                RED
            );

            appendSystemMessage(
                "ERROR: " +
                cleanException(ex)
            );
        }
    }

    // =========================================================
    // REFLECTION SESSION CREATION
    // =========================================================

    private Object createSimulationSession(
        String scenarioName
    ) throws Exception {

        Class<?> sessionClass =
                Class.forName(
                    "airport.SimulationSession"
                );

        Class<?> scenarioClass =
                Class.forName(
                    "airport.SimulationScenario"
                );

        Object scenario =
                Enum.valueOf(
                    (Class) scenarioClass,
                    scenarioName
                );

        Constructor<?>[] constructors =
                sessionClass.getDeclaredConstructors();

        for (
            Constructor<?> constructor :
            constructors
        ) {

            Class<?>[] types =
                    constructor.getParameterTypes();

            if (
                types.length == 0
            ) {
                continue;
            }

            if (
                !types[0]
                    .isAssignableFrom(
                        scenarioClass
                    )
                &&
                !scenarioClass
                    .isAssignableFrom(
                        types[0]
                    )
            ) {
                continue;
            }

            Object[] args =
                    new Object[
                        types.length
                    ];

            args[0] =
                    scenario;

            boolean possible = true;

            for (
                int i = 1;
                i < types.length;
                i++
            ) {

                if (
                    types[i].isInterface()
                ) {

                    args[i] =
                        createSessionListener(
                            types[i]
                        );

                } else if (
                    !types[i].isPrimitive()
                ) {

                    args[i] = null;

                } else {

                    possible = false;

                    break;
                }
            }

            if (!possible) {
                continue;
            }

            constructor.setAccessible(true);

            return constructor.newInstance(args);
        }

        throw new IllegalStateException(
            "Could not find a compatible SimulationSession constructor."
        );
    }

    // =========================================================
    // SESSION LISTENER PROXY
    // =========================================================

    private Object createSessionListener(
        Class<?> listenerType
    ) {

        return Proxy.newProxyInstance(
            listenerType.getClassLoader(),
            new Class<?>[]{
                listenerType
            },
            (proxy, method, args) -> {

                String name =
                        method.getName();

                if (
                    name.equals(
                        "onStarted"
                    )
                ) {

                    if (
                        args != null
                        &&
                        args.length > 0
                    ) {

                        Object candidate = args[0];
                        if (hasNoArgMethod(candidate, "getAircraftSnapshots")
                                || hasNoArgMethod(candidate, "getStatistics")) {
                            controller = candidate;
                        } else {
                            Object fromSession = invokeNoArg(session, "getController", "controller");
                            if (fromSession != null) controller = fromSession;
                        }
                    }

                    SwingUtilities.invokeLater(
                        () -> {

                            statusLabel.setText(
                                "● SIMULATION RUNNING"
                            );

                            statusLabel
                                .setForeground(
                                    GREEN
                                );
                        }
                    );
                }

                else if (
                    name.equals(
                        "onFinished"
                    )
                ) {

                    if (
                        args != null
                        &&
                        args.length > 0
                        &&
                        args[0] != null
                    ) {

                        controller =
                            args[0];
                    }

                    finishSimulation();
                }

                else if (
                    name.equals(
                        "onFailed"
                    )
                ) {

                    String message =
                            args != null
                            &&
                            args.length > 0
                            ?
                            String.valueOf(
                                args[0]
                            )
                            :
                            "Unknown simulation error.";

                    SwingUtilities.invokeLater(
                        () -> {

                            appendSystemMessage(
                                "SIMULATION ERROR: "
                                + message
                            );

                            running = false;

                            completed = true;

                            normalButton
                                .setEnabled(true);

                            congestionButton
                                .setEnabled(true);

                            statusLabel.setText(
                                "● ERROR"
                            );

                            statusLabel
                                .setForeground(
                                    RED
                                );
                        }
                    );
                }

                return null;
            }
        );
    }

    // =========================================================
    // FINISH
    // =========================================================

    private void finishSimulation() {

        SwingUtilities.invokeLater(
            () -> {

                if (completed) {
                    return;
                }

                finalElapsedMs =
                    getControllerElapsed();

                running = false;

                completed = true;

                normalButton.setEnabled(true);

                congestionButton.setEnabled(true);

                statusLabel.setText(
                    "● SIMULATION COMPLETE"
                );

                statusLabel.setForeground(
                    GREEN
                );

                scenarioLabel.setText(
                    "SCENARIO: COMPLETE"
                );

                updateDashboard();
            }
        );
    }

    // =========================================================
    // SPEED
    // =========================================================

    private void applySpeed() {

        if (controller == null) {
            return;
        }

        String value =
                String.valueOf(
                    speedBox.getSelectedItem()
                );

        double speed = 1.0;

        if (value.startsWith("0.5")) {
            speed = 0.5;
        }

        else if (value.startsWith("1.5")) {
            speed = 1.5;
        }

        else if (value.startsWith("2.0")) {
            speed = 2.0;
        }

        invoke(
            controller,
            "setSpeed",
            new Class<?>[]{
                double.class
            },
            new Object[]{
                speed
            }
        );
    }

    // =========================================================
    // REFRESH LOOP
    // =========================================================

    private void startRefreshLoop() {

        refreshTimer =
                new Timer(
                    120,
                    e -> {

                        discoverController();

                        updateDashboard();

                        checkAutomaticCompletion();
                    }
                );

        refreshTimer.start();
    }

    // =========================================================
    // ANIMATION LOOP
    // =========================================================

    private void startAnimationLoop() {

        animationTimer =
                new Timer(
                    35,
                    e -> {

                        if (mapPanel != null) {

                            mapPanel.tick();

                            mapPanel.repaint();
                        }
                        if (radarPanel != null) {
                            radarPanel.repaint();
                        }
                    }
                );

        animationTimer.start();
    }

    // =========================================================
    // DISCOVER CONTROLLER
    // =========================================================

    private void discoverController() {

        if (
            session == null
            ||
            controller != null
        ) {
            return;
        }

        Object found =
                invokeNoArg(
                    session,
                    "getController",
                    "controller"
                );

        if (found != null && (hasNoArgMethod(found, "getAircraftSnapshots")
                || hasNoArgMethod(found, "getStatistics"))) {
            controller = found;
        }
    }

    private static boolean hasNoArgMethod(Object target, String name) {
        return target != null && findMethod(target.getClass(), name) != null;
    }

    // =========================================================
    // UPDATE EVERYTHING
    // =========================================================

    private void updateDashboard() {
        if (controller == null) {
            if (!running) {
                elapsedLabel.setText("00:00.0");
            }
            return;
        }

        try {
            updateElapsed();
            updateResources();
            updateGates();
            updateAircraft();
            updateStatistics();
            if (mapPanel != null) {
                mapPanel.repaint();
            }
        } catch (RuntimeException ex) {
            // Do not silently hide a broken live-data refresh.
            statusLabel.setText("● LIVE DATA ERROR");
            statusLabel.setForeground(RED);
            appendSystemMessage("Dashboard refresh error: " + cleanException(ex));
            ex.printStackTrace();
        }
    }

    // =========================================================
    // ELAPSED
    // =========================================================

    private void updateElapsed() {

        long elapsed;

        if (completed) {

            elapsed =
                finalElapsedMs;
        }

        else {

            elapsed =
                getControllerElapsed();

            if (elapsed <= 0) {

                elapsed =
                    System.currentTimeMillis()
                    -
                    startWallTime;
            }
        }

        elapsedLabel.setText(
            formatElapsed(
                elapsed
            )
        );
    }

    private String formatElapsed(
        long milliseconds
    ) {

        double seconds =
                milliseconds / 1000.0;

        int minutes =
                (int)
                (seconds / 60);

        double remaining =
                seconds -
                minutes * 60;

        return String.format(
            "%02d:%04.1f",
            minutes,
            remaining
        );
    }

    private long getControllerElapsed() {

        Object value =
                invokeNoArg(
                    controller,
                    "getElapsedTime",
                    "elapsedTime"
                );

        return asLong(value);
    }

    // =========================================================
    // RESOURCES
    // =========================================================

    private void updateResources() {

        Object runway =
                invokeNoArg(
                    controller,
                    "getRunway"
                );

        String occupant =
                stringValue(
                    readValue(
                        runway,
                        "getOccupant",
                        "occupant"
                    )
                );

        if (
            occupant == null
            ||
            occupant.equalsIgnoreCase(
                "null"
            )
            ||
            occupant.isBlank()
        ) {

            runwayValue.setText(
                "FREE"
            );

            runwayValue.setForeground(
                GREEN
            );

        } else {

            runwayValue.setText(
                "OCCUPIED • " +
                occupant
            );

            runwayValue.setForeground(
                RED
            );
        }

        Object ground =
                invokeNoArg(
                    controller,
                    "getGroundOccupied",
                    "groundOccupied"
                );

        int groundCount =
                asInt(ground);

        if (
            ground == null
            &&
            controller != null
        ) {

            Object capacity =
                    invokeNoArg(
                        controller,
                        "getGroundCapacity"
                    );

            Object permits =
                    readValue(
                        capacity,
                        "availablePermits"
                    );

            if (permits != null) {

                groundCount =
                    Math.max(
                        0,
                        3 - asInt(permits)
                    );
            }
        }

        groundValue.setText(
            groundCount +
            " / 3"
        );

        groundValue.setForeground(
            groundCount >= 3
            ? RED
            : CYAN
        );

        Object truck =
                invokeNoArg(
                    controller,
                    "getRefuelOccupant",
                    "getRefuellingOccupant",
                    "getRefuelAircraft"
                );

        String truckText =
                stringValue(truck);

        if (
            truckText == null
            ||
            truckText.equalsIgnoreCase(
                "null"
            )
            ||
            truckText.isBlank()
        ) {

            truckValue.setText(
                "AVAILABLE"
            );

            truckValue.setForeground(
                GREEN
            );

        } else {

            truckValue.setText(
                "SERVICING • " +
                truckText
            );

            truckValue.setForeground(
                ORANGE
            );
        }

        Object atc =
                invokeNoArg(
                    controller,
                    "getAtc",
                    "getATC",
                    "getAtcController"
                );

        Object queue =
                readValue(
                    atc,
                    "getQueueSize",
                    "queueSize",
                    "getWaitingCount"
                );

        int queueCount =
                asInt(queue);

        queueValue.setText(
            queueCount +
            (
                queueCount == 1
                ? " WAITING"
                : " WAITING"
            )
        );

        queueValue.setForeground(
            queueCount > 0
            ? ORANGE
            : PURPLE
        );
    }

    // =========================================================
    // GATES
    // =========================================================

    private void updateGates() {

        Object gateManager =
                invokeNoArg(
                    controller,
                    "getGateManager"
                );

        Object snapshot =
                readValue(
                    gateManager,
                    "snapshot",
                    "statusSnapshot"
                );

        if (
            snapshot instanceof Map
        ) {

            Map<?, ?> map =
                    (Map<?, ?>)
                    snapshot;

            setGateText(
                gate1Label,
                map.get(1)
            );

            setGateText(
                gate2Label,
                map.get(2)
            );

            setGateText(
                gate3Label,
                map.get(3)
            );
        }
    }

    private void setGateText(
        JLabel label,
        Object value
    ) {

        if (
            value == null
            ||
            String.valueOf(
                value
            ).equalsIgnoreCase(
                "null"
            )
        ) {

            label.setText(
                "●  AVAILABLE"
            );

            label.setForeground(
                GREEN
            );

        } else {

            label.setText(
                "✈  " +
                String.valueOf(value)
            );

            label.setForeground(
                ORANGE
            );
        }
    }

    // =========================================================
    // AIRCRAFT
    // =========================================================

    private void updateAircraft() {

        Object snapshots =
                invokeNoArg(
                    controller,
                    "getAircraftSnapshots",
                    "getAircraftSnapshot"
                );

        if (snapshots instanceof List) {

            List<?> list =
                    new ArrayList<>(
                        (List<?>)
                        snapshots
                    );

            Collections.sort(
                list,
                Comparator.comparing(
                    x ->
                        stringValue(
                            readValue(
                                x,
                                "getFlightNumber",
                                "flightNumber",
                                "flight",
                                "getFlight"
                            )
                        ),
                    Comparator.nullsLast(
                        String::compareTo
                    )
                )
            );

            if (running && !list.isEmpty()
                    && statusLabel.getText().contains("WAITING FOR AIRCRAFT TELEMETRY")) {
                statusLabel.setText("● LIVE TELEMETRY CONNECTED");
                statusLabel.setForeground(GREEN);
            }

            for (
                int i = 0;
                i < aircraftCards.length;
                i++
            ) {

                if (
                    i < list.size()
                ) {

                    aircraftCards[i]
                        .update(
                            list.get(i)
                        );

                } else {

                    aircraftCards[i]
                        .standby();
                }
            }
        } else {
            for (AircraftCard card : aircraftCards) {
                card.standby();
            }
            if (running) {
                statusLabel.setText("● WAITING FOR AIRCRAFT TELEMETRY");
                statusLabel.setForeground(YELLOW);
            }
        }
    }

    // =========================================================
    // STATISTICS
    // =========================================================

    private void updateStatistics() {

        Object stats =
                invokeNoArg(
                    controller,
                    "getStatistics",
                    "getStats"
                );

        if (stats == null) {
            return;
        }

        int planes =
                asInt(
                    readValue(
                        stats,
                        "getPlanesServed",
                        "planesServed"
                    )
                );

        int passengers =
                asInt(
                    readValue(
                        stats,
                        "getPassengersBoarded",
                        "passengersBoarded"
                    )
                );

        long min =
                asLong(
                    readValue(
                        stats,
                        "getMinimumWait",
                        "getMinWait",
                        "minimumWait"
                    )
                );

        double avg =
                asDouble(
                    readValue(
                        stats,
                        "getAverageWait",
                        "averageWait"
                    )
                );

        long max =
                asLong(
                    readValue(
                        stats,
                        "getMaximumWait",
                        "getMaxWait",
                        "maximumWait"
                    )
                );

        int emergency =
                asInt(
                    readValue(
                        stats,
                        "getEmergencyLandings",
                        "emergencyLandings"
                    )
                );

        int refuels =
                asInt(
                    readValue(
                        stats,
                        "getRefuelRequests",
                        "getRefuellingOperations",
                        "refuelRequests"
                    )
                );

        long runwayBusy =
                asLong(
                    readValue(
                        stats,
                        "getRunwayBusyMs",
                        "runwayBusyMs"
                    )
                );

        long elapsed =
                Math.max(
                    1,
                    getControllerElapsed()
                );

        double utilisation =
                (
                    runwayBusy *
                    100.0
                )
                /
                elapsed;

        utilisation =
                Math.min(
                    100.0,
                    utilisation
                );

        planesValue.setText(
            String.valueOf(
                planes
            )
        );

        passengersValue.setText(
            String.valueOf(
                passengers
            )
        );

        minWaitValue.setText(
            min + " ms"
        );

        avgWaitValue.setText(
            String.format(
                "%.1f ms",
                avg
            )
        );

        maxWaitValue.setText(
            max + " ms"
        );

        emergencyValue.setText(
            String.valueOf(
                emergency
            )
        );

        refuelValue.setText(
            String.valueOf(
                refuels
            )
        );

        utilizationValue.setText(
            String.format(
                "%.1f%%",
                utilisation
            )
        );

        boolean sanity =
                sanityCheck();

        if (completed) {

            sanityValue.setText(
                sanity
                ?
                "PASS"
                :
                "FAIL"
            );

            sanityValue.setForeground(
                sanity
                ?
                GREEN
                :
                RED
            );
        }
    }

    // =========================================================
    // SANITY CHECK
    // =========================================================

    private boolean sanityCheck() {

        Object gateManager =
                invokeNoArg(
                    controller,
                    "getGateManager"
                );

        Object empty =
                readValue(
                    gateManager,
                    "allEmpty"
                );

        boolean gatesEmpty =
                empty == null
                ||
                asBoolean(empty);

        Object runway =
                invokeNoArg(
                    controller,
                    "getRunway"
                );

        String runwayOccupant =
                stringValue(
                    readValue(
                        runway,
                        "getOccupant",
                        "occupant"
                    )
                );

        boolean runwayFree =
                runwayOccupant == null
                ||
                runwayOccupant.isBlank();

        int ground =
                asInt(
                    invokeNoArg(
                        controller,
                        "getGroundOccupied"
                    )
                );

        Object truck =
                invokeNoArg(
                    controller,
                    "getRefuelOccupant",
                    "getRefuellingOccupant"
                );

        boolean truckFree =
                truck == null
                ||
                String.valueOf(
                    truck
                ).isBlank();

        return
            gatesEmpty
            &&
            runwayFree
            &&
            ground == 0
            &&
            truckFree;
    }

    // =========================================================
    // AUTOMATIC COMPLETION
    // =========================================================

    private void checkAutomaticCompletion() {

        if (
            !running
            ||
            controller == null
        ) {
            return;
        }

        Object stats =
                invokeNoArg(
                    controller,
                    "getStatistics",
                    "getStats"
                );

        if (stats == null) {
            return;
        }

        int served =
                asInt(
                    readValue(
                        stats,
                        "getPlanesServed",
                        "planesServed"
                    )
                );

        if (
            served >= 6
            &&
            sanityCheck()
        ) {

            finishSimulation();
        }
    }

    // =========================================================
    // LOGGER BRIDGE
    // =========================================================

    private void installLoggerBridge() {

        try {

            Class<?> logger =
                    Class.forName(
                        "airport.SimulationLogger"
                    );

            Class<?> listener =
                    Class.forName(
                        "airport.SimulationLogger$Listener"
                    );

            Object proxy =
                    Proxy.newProxyInstance(
                        listener.getClassLoader(),
                        new Class<?>[]{
                            listener
                        },
                        (p, method, args) -> {

                            if (
                                args == null
                                ||
                                args.length < 4
                            ) {
                                return null;
                            }

                            long elapsed =
                                    asLong(
                                        args[0]
                                    );

                            String thread =
                                    String.valueOf(
                                        args[1]
                                    );

                            String category =
                                    String.valueOf(
                                        args[2]
                                    );

                            String message =
                                    String.valueOf(
                                        args[3]
                                    );

                            SwingUtilities.invokeLater(
                                () ->
                                    appendLog(
                                        elapsed,
                                        thread,
                                        category,
                                        message
                                    )
                            );

                            return null;
                        }
                    );

            Method addListener =
                    logger.getMethod(
                        "addListener",
                        listener
                    );

            addListener.invoke(
                null,
                proxy
            );

        } catch (Exception ex) {

            appendSystemMessage(
                "Logger bridge unavailable."
            );
        }
    }

    // =========================================================
    // LOG OUTPUT
    // =========================================================

    private void appendLog(
        long elapsed,
        String thread,
        String category,
        String message
    ) {

        if (logArea == null) {
            return;
        }

        String line =
                String.format(
                    "[%6.1fs]  %-22s  %-13s  %s%n",
                    elapsed / 1000.0,
                    thread,
                    category,
                    message
                );

        logArea.append(line);

        if (
            logArea.getLineCount()
            > 800
        ) {

            String text =
                    logArea.getText();

            int first =
                    text.indexOf('\n');

            if (first >= 0) {

                logArea.setText(
                    text.substring(
                        first + 1
                    )
                );
            }
        }
    }

    private void appendSystemMessage(
        String message
    ) {

        if (logArea == null) {
            return;
        }

        logArea.append(
            "\n[SYSTEM]  " +
            message +
            "\n"
        );
    }

    // =========================================================
    // RESET CARDS
    // =========================================================

    private void resetCards() {

        for (
            AircraftCard card :
            aircraftCards
        ) {

            if (card != null) {
                card.standby();
            }
        }
    }

    // =========================================================
    // CUSTOM BUTTON
    // =========================================================

    private JButton createButton(
        String text,
        Color accent
    ) {

        JButton button =
                new JButton(text) {

                    private static final long
                        serialVersionUID = 1L;

                    @Override
                    protected void paintComponent(
                        Graphics g
                    ) {

                        Graphics2D g2 =
                                (Graphics2D)
                                g.create();

                        g2.setRenderingHint(
                            RenderingHints
                                .KEY_ANTIALIASING,
                            RenderingHints
                                .VALUE_ANTIALIAS_ON
                        );

                        Color base =
                                isEnabled()
                                ?
                                accent
                                :
                                new Color(
                                    55,
                                    66,
                                    79
                                );

                        if (
                            getModel()
                                .isRollover()
                        ) {

                            base =
                                base.brighter();
                        }

                        g2.setPaint(
                            new GradientPaint(
                                0,
                                0,
                                base.brighter(),
                                0,
                                getHeight(),
                                base.darker()
                            )
                        );

                        g2.fillRoundRect(
                            0,
                            0,
                            getWidth(),
                            getHeight(),
                            12,
                            12
                        );

                        g2.setColor(
                            new Color(
                                255,
                                255,
                                255,
                                55
                            )
                        );

                        g2.drawRoundRect(
                            0,
                            0,
                            getWidth() - 1,
                            getHeight() - 1,
                            12,
                            12
                        );

                        g2.setColor(
                            Color.WHITE
                        );

                        g2.setFont(
                            new Font(
                                "Segoe UI",
                                Font.BOLD,
                                11
                            )
                        );

                        String t =
                                getText();

                        int tw =
                                g2.getFontMetrics()
                                    .stringWidth(t);

                        int tx =
                                (
                                    getWidth()
                                    -
                                    tw
                                )
                                / 2;

                        int ty =
                                (
                                    getHeight()
                                    +
                                    g2.getFontMetrics()
                                        .getAscent()
                                    -
                                    g2.getFontMetrics()
                                        .getDescent()
                                )
                                / 2;

                        g2.drawString(
                            t,
                            tx,
                            ty
                        );

                        g2.dispose();
                    }
                };

        button.setPreferredSize(
            new Dimension(
                135,
                38
            )
        );

        button.setMinimumSize(
            new Dimension(
                135,
                38
            )
        );

        button.setMaximumSize(
            new Dimension(
                150,
                38
            )
        );

        button.setContentAreaFilled(
            false
        );

        button.setBorderPainted(
            false
        );

        button.setFocusPainted(
            false
        );

        button.setOpaque(false);

        button.setMargin(
            new Insets(
                0,
                0,
                0,
                0
            )
        );

        button.setCursor(
            new Cursor(
                Cursor.HAND_CURSOR
            )
        );

        return button;
    }

    // =========================================================
    // AIRCRAFT CARD
    // =========================================================

    private class AircraftCard
            extends JPanel {

        private static final long
                serialVersionUID = 1L;

        private final JLabel flight;

        private final JLabel status;

        private final JLabel passenger;

        private final JLabel fuel;

        private final JLabel gate;

        private final ProgressStrip progress;

        private AircraftCard(
            String flightNumber
        ) {

            setOpaque(true);
            setBackground(new Color(8, 18, 30));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseEntered(java.awt.event.MouseEvent e) {
                    setBackground(new Color(13, 31, 48));
                    setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(CYAN, 1), new EmptyBorder(9, 10, 8, 10)));
                    repaint();
                }
                @Override public void mouseExited(java.awt.event.MouseEvent e) {
                    setBackground(new Color(8, 18, 30));
                    setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER), new EmptyBorder(9, 10, 8, 10)));
                    repaint();
                }
            });

            setLayout(
                new BorderLayout(
                    5,
                    5
                )
            );

            setBorder(
                BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(
                        BORDER
                    ),
                    new EmptyBorder(
                        9,
                        10,
                        8,
                        10
                    )
                )
            );

            flight =
                    new JLabel(
                        flightNumber
                    );

            flight.setForeground(
                WHITE
            );

            flight.setFont(
                new Font(
                    "Segoe UI",
                    Font.BOLD,
                    15
                )
            );

            status =
                    new JLabel(
                        "STANDBY"
                    );

            status.setForeground(
                MUTED
            );

            status.setFont(
                new Font(
                    "Segoe UI",
                    Font.BOLD,
                    9
                )
            );

            passenger =
                    smallLabel(
                        "PAX  --"
                    );

            fuel =
                    smallLabel(
                        "FUEL  --"
                    );

            gate =
                    smallLabel(
                        "GATE  --"
                    );

            JPanel top =
                    new JPanel(
                        new BorderLayout()
                    );

            top.setOpaque(false);

            top.add(
                flight,
                BorderLayout.WEST
            );

            top.add(
                status,
                BorderLayout.EAST
            );

            add(
                top,
                BorderLayout.NORTH
            );

            JPanel info =
                    new JPanel(
                        new GridLayout(
                            1,
                            3,
                            4,
                            0
                        )
                    );

            info.setOpaque(false);

            info.add(passenger);

            info.add(fuel);

            info.add(gate);

            add(
                info,
                BorderLayout.CENTER
            );

            progress =
                    new ProgressStrip();

            add(
                progress,
                BorderLayout.SOUTH
            );
        }

        private JLabel smallLabel(
            String text
        ) {

            JLabel label =
                    new JLabel(text);

            label.setForeground(
                MUTED
            );

            label.setFont(
                new Font(
                    "Consolas",
                    Font.PLAIN,
                    9
                )
            );

            return label;
        }

        private void standby() {

            status.setText(
                "STANDBY"
            );

            status.setForeground(
                MUTED
            );

            passenger.setText(
                "PAX  --"
            );

            fuel.setText(
                "FUEL  --"
            );

            gate.setText(
                "GATE  --"
            );

            progress.setValue(
                0
            );

            progress.setText(
                "WAITING"
            );

            progress.setAccent(
                MUTED
            );
        }

        private void update(
            Object snapshot
        ) {

            String flightNumber =
                    stringValue(
                        readValue(
                            snapshot,
                            "getFlightNumber",
                            "flightNumber",
                            "getFlight",
                            "flight"
                        )
                    );

            if (
                flightNumber != null
                &&
                !flightNumber.isBlank()
            ) {

                flight.setText(
                    flightNumber
                );
            }

            String state =
                    stringValue(
                        readValue(
                            snapshot,
                            "getStatus",
                            "status"
                        )
                    );

            if (
                state == null
                ||
                state.isBlank()
            ) {

                state = "ACTIVE";
            }

            boolean emergency =
                    asBoolean(
                        readValue(
                            snapshot,
                            "isEmergency",
                            "getEmergency",
                            "emergency"
                        )
                    );

            int passengers =
                    asInt(
                        readValue(
                            snapshot,
                            "getPassengers",
                            "passengers",
                            "passengerCount"
                        )
                    );

            int fuelPercent =
                    asInt(
                        readValue(
                            snapshot,
                            "getFuelPercent",
                            "fuelPercent",
                            "fuel"
                        )
                    );

            int gateNumber =
                    asInt(
                        readValue(
                            snapshot,
                            "getGateNumber",
                            "gateNumber",
                            "gate"
                        )
                    );

            int progressValue =
                    asInt(
                        readValue(
                            snapshot,
                            "getProgress",
                            "progress"
                        )
                    );
            if (progressValue <= 0) {
                progressValue = phaseProgress(state);
            }

            passenger.setText(
                "PAX  " +
                passengers
            );

            fuel.setText(
                "FUEL  " +
                (
                    fuelPercent > 0
                    ?
                    fuelPercent + "%"
                    :
                    "--"
                )
            );

            gate.setText(
                "GATE  " +
                (
                    gateNumber > 0
                    ?
                    gateNumber
                    :
                    "--"
                )
            );

            if (emergency) {

                status.setText(
                    "⚠ EMERGENCY"
                );

                status.setForeground(
                    RED
                );

                progress.setAccent(
                    RED
                );

            } else {

                status.setText(
                    state.toUpperCase()
                );

                Color c =
                        statusColour(
                            state
                        );

                status.setForeground(c);

                progress.setAccent(c);
            }

            progress.setValue(
                Math.max(
                    0,
                    Math.min(
                        100,
                        progressValue
                    )
                )
            );

            progress.setText(
                state.toUpperCase()
            );
        }

        private int phaseProgress(String state) {
            String s = state == null ? "" : state.toUpperCase();
            if (s.contains("DEPARTED") || s.contains("COMPLETE") || s.contains("FINISHED")) return 100;
            if (s.contains("TAKING OFF") || s.contains("TAKING_OFF")) return 94;
            if (s.contains("TAXIING TO RUNWAY")) return 86;
            if (s.contains("WAITING FOR DEPARTURE")) return 78;
            if (s.contains("BOARDING")) return 68;
            if (s.contains("REFUEL")) return 59;
            if (s.contains("CLEAN") || s.contains("SUPPL")) return 49;
            if (s.contains("DISEMBARK")) return 39;
            if (s.contains("DOCK") || s.contains("GATE")) return 31;
            if (s.contains("TAXIING TO GATE")) return 23;
            if (s.contains("LANDING") || s.contains("RUNWAY")) return 15;
            if (s.contains("APPROACH") || s.contains("WAITING") || s.contains("SCHEDULED")) return 5;
            return 8;
        }

        private Color statusColour(
            String state
        ) {

            String s =
                    state.toUpperCase();

            if (
                s.contains("WAIT")
            ) {
                return ORANGE;
            }

            if (
                s.contains("REFUEL")
                ||
                s.contains("CLEAN")
                ||
                s.contains("BOARD")
                ||
                s.contains("GATE")
            ) {
                return CYAN;
            }

            if (
                s.contains("TAKE")
                ||
                s.contains("DEPART")
                ||
                s.contains("COMPLETE")
            ) {
                return GREEN;
            }

            if (
                s.contains("ERROR")
            ) {
                return RED;
            }

            return BLUE;
        }
    }

    // =========================================================
    // CUSTOM PROGRESS STRIP
    // =========================================================

    private class ProgressStrip
            extends JPanel {

        private static final long
                serialVersionUID = 1L;

        private int value = 0;

        private String text = "WAITING";

        private Color accent = BLUE;

        private ProgressStrip() {

            setPreferredSize(
                new Dimension(
                    100,
                    18
                )
            );

            setOpaque(false);
        }

        private void setValue(
            int value
        ) {

            this.value =
                    Math.max(
                        0,
                        Math.min(
                            100,
                            value
                        )
                    );

            repaint();
        }

        private void setText(
            String text
        ) {

            this.text =
                    text == null
                    ?
                    ""
                    :
                    text;

            repaint();
        }

        private void setAccent(
            Color accent
        ) {

            this.accent =
                    accent == null
                    ?
                    BLUE
                    :
                    accent;

            repaint();
        }

        @Override
        protected void paintComponent(
            Graphics g
        ) {

            Graphics2D g2 =
                    (Graphics2D)
                    g.create();

            g2.setRenderingHint(
                RenderingHints
                    .KEY_ANTIALIASING,
                RenderingHints
                    .VALUE_ANTIALIAS_ON
            );

            int w = getWidth();

            int h = getHeight();

            g2.setColor(
                new Color(
                    4,
                    10,
                    17
                )
            );

            g2.fillRoundRect(
                0,
                0,
                w,
                h,
                8,
                8
            );

            int fill =
                    (int)
                    (
                        w *
                        value /
                        100.0
                    );

            if (fill > 0) {

                g2.setColor(
                    accent
                );

                g2.fillRoundRect(
                    0,
                    0,
                    fill,
                    h,
                    8,
                    8
                );
            }

            g2.setColor(
                WHITE
            );

            g2.setFont(
                new Font(
                    "Segoe UI",
                    Font.BOLD,
                    8
                )
            );

            String display =
                    text +
                    "   " +
                    value +
                    "%";

            int tw =
                    g2.getFontMetrics()
                        .stringWidth(
                            display
                        );

            g2.drawString(
                display,
                Math.max(
                    4,
                    (w - tw) / 2
                ),
                13
            );

            g2.dispose();
        }
    }

    // =========================================================
    // DEDICATED AIRSPACE RADAR
    // =========================================================

    private class RadarPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private double angle = 0;
        RadarPanel() {
            setOpaque(true);
            setBackground(new Color(24, 25, 26));
            setPreferredSize(new Dimension(0, 200));
            setBorder(BorderFactory.createLineBorder(new Color(112, 82, 49)));
        }
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g.setPaint(new GradientPaint(0, 0, new Color(27, 28, 28), w, h, new Color(43, 36, 29)));
            g.fillRect(0, 0, w, h);
            g.setColor(new Color(35, 90, 90, 65));
            for (int x = 0; x < w; x += 32) g.drawLine(x, 0, x, h);
            for (int y = 0; y < h; y += 32) g.drawLine(0, y, w, y);
            int cx = w / 2, cy = h / 2, r = Math.min(h / 2 - 16, w / 5);
            g.setStroke(new BasicStroke(1.2f));
            for (int k = 1; k <= 4; k++) {
                int rr = r * k / 4;
                g.setColor(new Color(42, 188, 151, 95));
                g.drawOval(cx - rr, cy - rr, rr * 2, rr * 2);
            }
            g.drawLine(cx - r, cy, cx + r, cy);
            g.drawLine(cx, cy - r, cx, cy + r);
            angle += 0.025;
            if (angle > Math.PI * 2) angle = 0;
            for (int i = 28; i >= 0; i--) {
                double a = angle - i * 0.035;
                int ex = cx + (int)(Math.cos(a) * r);
                int ey = cy + (int)(Math.sin(a) * r);
                g.setColor(new Color(42, 230, 167, Math.max(4, 100 - i * 3)));
                g.setStroke(new BasicStroke(i < 3 ? 2.2f : 1f));
                g.drawLine(cx, cy, ex, ey);
            }
            g.setColor(new Color(57, 255, 188));
            g.fillOval(cx - 4, cy - 4, 8, 8);
            Object result = invokeNoArg(controller, "getAircraftSnapshots", "getAircraftSnapshot");
            if (result instanceof List<?>) {
                int i = 0;
                for (Object snap : (List<?>) result) {
                    String flight = stringValue(readValue(snap, "getFlightNumber", "flightNumber", "getFlight", "flight"));
                    String st = stringValue(readValue(snap, "getStatus", "status"));
                    if (flight == null || st == null || st.toUpperCase().contains("DEPARTED") || st.toUpperCase().contains("COMPLETE")) continue;
                    int a = Math.floorMod(flight.hashCode(), 360);
                    double distance = r * (0.25 + (Math.floorMod(flight.hashCode() / 7, 60) / 100.0));
                    int px = cx + (int)(Math.cos(Math.toRadians(a)) * distance);
                    int py = cy + (int)(Math.sin(Math.toRadians(a)) * distance);
                    boolean emergency = asBoolean(readValue(snap, "isEmergency", "getEmergency", "emergency"));
                    g.setColor(emergency ? RED : CYAN);
                    g.fillOval(px - 4, py - 4, 8, 8);
                    g.setFont(new Font("Consolas", Font.BOLD, 10));
                    g.drawString(flight, px + 7, py - 5);
                    i++;
                }
            }
            g.setFont(new Font("Segoe UI", Font.BOLD, 10));
            g.setColor(new Color(123, 220, 197));
            g.drawString("SURVEILLANCE RADAR  /  RANGE RELATIVE  /  SWEEP ACTIVE", 14, 20);
            g.setColor(MUTED);
            g.drawString("N", cx - 4, cy - r - 5);
            g.drawString("E", cx + r + 7, cy + 4);
            g.drawString("S", cx - 4, cy + r + 14);
            g.drawString("W", cx - r - 15, cy + 4);
            g.dispose();
        }
    }

    // =========================================================
    // CUSTOM AIRPORT MAP
    // =========================================================

    private class AirportMapPanel
            extends JPanel {

        private static final long
                serialVersionUID = 1L;

        private double tick = 0;

        private double radarAngle = 0;

        private AirportMapPanel() {

            setMinimumSize(new Dimension(0, 420));
            setPreferredSize(new Dimension(0, 500));

            setOpaque(true);

            setBackground(new Color(22, 25, 27));
        }

        private void tick() {

            tick +=
                    running
                    ?
                    0.035
                    :
                    0.012;

            radarAngle += 0.055;

            if (
                tick > 10000
            ) {
                tick = 0;
            }

            if (
                radarAngle >
                Math.PI * 2
            ) {
                radarAngle = 0;
            }
        }

        @Override
        protected void paintComponent(
            Graphics g
        ) {

            super.paintComponent(g);

            Graphics2D g2 =
                    (Graphics2D)
                    g.create();

            g2.setRenderingHint(
                RenderingHints
                    .KEY_ANTIALIASING,
                RenderingHints
                    .VALUE_ANTIALIAS_ON
            );

            int w = getWidth();

            int h = getHeight();

            // -------------------------------------------------
            // SKY / AIRPORT BACKGROUND
            // -------------------------------------------------

            g2.setPaint(
                new GradientPaint(
                    0,
                    0,
                    new Color(
                        8,
                        24,
                        39
                    ),
                    0,
                    h,
                    new Color(
                        2,
                        9,
                        16
                    )
                )
            );

            g2.fillRect(
                0,
                0,
                w,
                h
            );

            // -------------------------------------------------
            // GRID
            // -------------------------------------------------

            g2.setColor(
                new Color(
                    19,
                    45,
                    64
                )
            );

            for (
                int x = 0;
                x < w;
                x += 38
            ) {

                g2.drawLine(
                    x,
                    0,
                    x,
                    h
                );
            }

            for (
                int y = 0;
                y < h;
                y += 32
            ) {

                g2.drawLine(
                    0,
                    y,
                    w,
                    y
                );
            }

            // -------------------------------------------------
            // FUTURISTIC HUD / SCANNING LAYER
            // -------------------------------------------------
            int scanX = (int) ((tick * 95) % Math.max(1, w));
            g2.setPaint(new GradientPaint(scanX - 34, 0, new Color(38, 214, 235, 0), scanX, 0, new Color(38, 214, 235, 24)));
            g2.fillRect(Math.max(0, scanX - 34), 0, 34, h);
            g2.setColor(new Color(38, 214, 235, 70));
            g2.setStroke(new BasicStroke(1f));
            int corner = 24;
            g2.drawLine(14, 14, 14 + corner, 14); g2.drawLine(14, 14, 14, 14 + corner);
            g2.drawLine(w - 14, 14, w - 14 - corner, 14); g2.drawLine(w - 14, 14, w - 14, 14 + corner);
            g2.drawLine(14, h - 14, 14 + corner, h - 14); g2.drawLine(14, h - 14, 14, h - 14 - corner);
            g2.drawLine(w - 14, h - 14, w - 14 - corner, h - 14); g2.drawLine(w - 14, h - 14, w - 14, h - 14 - corner);
            g2.setFont(new Font("Consolas", Font.BOLD, 9));
            g2.setColor(new Color(97, 181, 204, 170));
            g2.drawString("APAC / SURFACE RADAR", 27, 31);
            g2.drawString("SYS " + (running ? "ONLINE" : "STANDBY") + "  •  T+" + formatElapsed(running ? Math.max(0, System.currentTimeMillis() - startWallTime) : finalElapsedMs), Math.max(30, w - 270), 31);

            // -------------------------------------------------
            // RUNWAY
            // -------------------------------------------------

            int runwayX = 45;

            int runwayY =
                    Math.max(205, h / 2 - 42);

            int runwayW =
                    w - 90;

            int runwayH = 84;

            g2.setColor(
                new Color(
                    3,
                    8,
                    14
                )
            );

            g2.fillRoundRect(
                runwayX,
                runwayY,
                runwayW,
                runwayH,
                20,
                20
            );

            g2.setColor(
                new Color(
                    54,
                    79,
                    101
                )
            );

            g2.setStroke(
                new BasicStroke(
                    2f
                )
            );

            g2.drawRoundRect(
                runwayX,
                runwayY,
                runwayW,
                runwayH,
                20,
                20
            );

            // runway centre dashes

            g2.setColor(
                new Color(
                    210,
                    214,
                    216
                )
            );

            g2.setStroke(
                new BasicStroke(
                    3f
                )
            );

            for (
                int x =
                    runwayX + 20;
                x <
                    runwayX +
                    runwayW -
                    20;
                x += 45
            ) {

                g2.drawLine(
                    x,
                    runwayY +
                    runwayH / 2,
                    x + 23,
                    runwayY +
                    runwayH / 2
                );
            }

            // runway lights

            for (
                int x =
                    runwayX + 10;
                x <
                    runwayX +
                    runwayW -
                    10;
                x += 28
            ) {

                Color light =
                        (
                            (
                                x / 28
                                +
                                (int)
                                (
                                    tick *
                                    10
                                )
                            )
                            %
                            3
                            == 0
                        )
                        ?
                        CYAN
                        :
                        new Color(
                            45,
                            98,
                            121
                        );

                g2.setColor(light);

                g2.fillOval(
                    x,
                    runwayY - 7,
                    5,
                    5
                );

                g2.fillOval(
                    x,
                    runwayY +
                    runwayH +
                    2,
                    5,
                    5
                );
            }

            // runway numbers

            g2.setFont(
                new Font(
                    "Segoe UI",
                    Font.BOLD,
                    14
                )
            );

            g2.setColor(
                WHITE
            );

            g2.drawString(
                "01",
                runwayX + 14,
                runwayY + 25
            );

            g2.drawString(
                "19",
                runwayX +
                runwayW -
                35,
                runwayY + 25
            );

            // -------------------------------------------------
            // TERMINAL
            // -------------------------------------------------

            int terminalW =
                    Math.min(
                        340,
                        w / 3
                    );

            int terminalX =
                    w / 2 -
                    terminalW / 2;

            int terminalY = 12;

            g2.setColor(
                new Color(
                    21,
                    40,
                    61
                )
            );

            g2.fillRoundRect(
                terminalX,
                terminalY,
                terminalW,
                66,
                12,
                12
            );

            g2.setColor(
                CYAN
            );

            g2.drawRoundRect(
                terminalX,
                terminalY,
                terminalW,
                66,
                12,
                12
            );

            g2.setColor(
                new Color(
                    70,
                    202,
                    224
                )
            );

            for (
                int x =
                    terminalX + 18;
                x <
                    terminalX +
                    terminalW -
                    18;
                x += 28
            ) {

                g2.fillRoundRect(
                    x,
                    terminalY + 18,
                    18,
                    22,
                    4,
                    4
                );
            }

            g2.setColor(WHITE);

            g2.setFont(
                new Font(
                    "Segoe UI",
                    Font.BOLD,
                    10
                )
            );

            g2.drawString(
                "ASIA PACIFIC TERMINAL",
                terminalX +
                86,
                terminalY + 57
            );

            // -------------------------------------------------
            // CONTROL TOWER
            // -------------------------------------------------

            int towerX = 70;

            int towerY = 14;

            g2.setColor(
                new Color(
                    43,
                    66,
                    87
                )
            );

            g2.fillRoundRect(
                towerX,
                towerY + 23,
                72,
                54,
                9,
                9
            );

            g2.setColor(
                CYAN
            );

            g2.fillRoundRect(
                towerX + 9,
                towerY + 34,
                54,
                21,
                5,
                5
            );

            g2.setColor(
                new Color(
                    64,
                    94,
                    119
                )
            );

            g2.fillRect(
                towerX + 27,
                towerY + 77,
                18,
                30
            );

            g2.setColor(
                GREEN
            );

            g2.fillOval(
                towerX + 33,
                towerY + 8,
                7,
                7
            );

            // Radar is rendered in its own dedicated panel above the airport map.

            // -------------------------------------------------
            // GATE POSITIONS
            // -------------------------------------------------

            int gateY =
                    h - 83;

            int gateWidth =
                    Math.min(
                        260,
                        (w - 150) / 3
                    );

            int[] gateX = {
                45,
                w / 2 -
                gateWidth / 2,
                w - 45 -
                gateWidth
            };

            drawTaxiway(
                g2,
                gateX[0] +
                gateWidth / 2,
                runwayY +
                runwayH,
                gateX[0] +
                gateWidth / 2,
                gateY
            );

            drawTaxiway(
                g2,
                gateX[1] +
                gateWidth / 2,
                runwayY +
                runwayH,
                gateX[1] +
                gateWidth / 2,
                gateY
            );

            drawTaxiway(
                g2,
                gateX[2] +
                gateWidth / 2,
                runwayY +
                runwayH,
                gateX[2] +
                gateWidth / 2,
                gateY
            );

            drawGate(
                g2,
                gateX[0],
                gateY,
                gateWidth,
                1
            );

            drawGate(
                g2,
                gateX[1],
                gateY,
                gateWidth,
                2
            );

            drawGate(
                g2,
                gateX[2],
                gateY,
                gateWidth,
                3
            );

            // -------------------------------------------------
            // ANIMATED AIRCRAFT
            // -------------------------------------------------

            drawAnimatedAircraft(
                g2,
                runwayX,
                runwayY,
                runwayW,
                runwayH
            );

            g2.dispose();
        }

        private void drawTaxiway(
            Graphics2D g2,
            int x1,
            int y1,
            int x2,
            int y2
        ) {

            g2.setColor(
                new Color(
                    53,
                    84,
                    100
                )
            );

            g2.setStroke(
                new BasicStroke(
                    10f,
                    BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND
                )
            );

            g2.drawLine(
                x1,
                y1,
                x2,
                y2
            );

            g2.setColor(new Color(38, 214, 235, 145));
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{3f, 11f}, (float)(tick * 8 % 14)));
            g2.drawLine(x1, y1, x2, y2);

            g2.setColor(
                YELLOW
            );

            g2.setStroke(
                new BasicStroke(
                    1.5f,
                    BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND,
                    0,
                    new float[]{
                        8,
                        8
                    },
                    0
                )
            );

            g2.drawLine(
                x1,
                y1,
                x2,
                y2
            );
        }

        private void drawGate(
            Graphics2D g2,
            int x,
            int y,
            int width,
            int number
        ) {

            String occupied =
                    gateFlight(
                        number
                    );

            boolean active =
                    occupied != null;

            Color accent =
                    active
                    ?
                    ORANGE
                    :
                    GREEN;

            g2.setColor(
                new Color(
                    12,
                    26,
                    42
                )
            );

            g2.fillRoundRect(
                x,
                y,
                width,
                64,
                12,
                12
            );

            g2.setColor(
                accent
            );

            g2.setStroke(
                new BasicStroke(
                    2f
                )
            );

            g2.drawRoundRect(
                x,
                y,
                width,
                64,
                12,
                12
            );

            g2.setColor(
                accent
            );

            g2.fillOval(
                x + 14,
                y + 13,
                8,
                8
            );

            g2.setColor(
                MUTED
            );

            g2.setFont(
                new Font(
                    "Segoe UI",
                    Font.BOLD,
                    9
                )
            );

            g2.drawString(
                "GATE " + number,
                x + 30,
                y + 21
            );

            g2.setColor(
                active
                ?
                WHITE
                :
                MUTED
            );

            g2.setFont(
                new Font(
                    "Segoe UI",
                    Font.BOLD,
                    12
                )
            );

            g2.drawString(
                active
                ?
                occupied
                :
                "AVAILABLE",
                x + 30,
                y + 43
            );
        }

        private String gateFlight(
            int number
        ) {

            Object manager =
                    invokeNoArg(
                        controller,
                        "getGateManager"
                    );

            Object snapshot =
                    readValue(
                        manager,
                        "snapshot",
                        "statusSnapshot"
                    );

            if (
                snapshot instanceof Map
            ) {

                Object value =
                        (
                            (Map<?, ?>)
                            snapshot
                        ).get(number);

                if (
                    value != null
                    &&
                    !String.valueOf(
                        value
                    ).equalsIgnoreCase(
                        "null"
                    )
                ) {

                    return String.valueOf(
                        value
                    );
                }
            }

            return null;
        }

        private void drawAnimatedAircraft(Graphics2D g2, int runwayX, int runwayY, int runwayW, int runwayH) {
            Object result = invokeNoArg(controller, "getAircraftSnapshots", "getAircraftSnapshot");
            if (!(result instanceof List<?>)) {
                g2.setFont(new Font("Consolas", Font.BOLD, 11));
                g2.setColor(MUTED);
                g2.drawString("AWAITING LIVE AIRCRAFT TELEMETRY", 24, getHeight() - 22);
                return;
            }

            int w = getWidth();
            int h = getHeight();
            int gateWidth = Math.min(230, Math.max(150, (w - 180) / 3));
            int[] gateX = {45, w / 2 - gateWidth / 2, w - 45 - gateWidth};
            int gateY = h - 110;
            int lane = 0;

            for (Object snapshot : (List<?>) result) {
                String flight = stringValue(readValue(snapshot, "getFlightNumber", "flightNumber", "getFlight", "flight"));
                String status = stringValue(readValue(snapshot, "getStatus", "status"));
                if (flight == null || status == null) continue;
                String state = status.toUpperCase();
                if (state.contains("DEPARTED") || state.contains("COMPLETE") || state.contains("FINISHED")) continue;

                int gate = asInt(readValue(snapshot, "getGateNumber", "gateNumber", "gate"));
                int progress = Math.max(0, Math.min(100, asInt(readValue(snapshot, "getProgress", "progress"))));
                boolean emergency = asBoolean(readValue(snapshot, "isEmergency", "getEmergency", "emergency"));
                int flightIndex = 0;
                try { flightIndex = Integer.parseInt(flight.replaceAll("\\D", "")) - 101; } catch (RuntimeException ignored) { }
                double pulse = (Math.sin(tick * 2.2 + flightIndex * 1.7) + 1.0) / 2.0;
                Color accent = emergency ? RED : (flightIndex % 2 == 0 ? CYAN : BLUE);
                int x;
                int y;

                if (state.contains("APPROACH") || state.contains("WAITING FOR ATC") || state.contains("EMERGENCY WAITING") || state.contains("SCHEDULED") || state.contains("WAITING TO LAND")) {
                    // Separate aircraft along a holding arc so they never pile onto one point.
                    double angle = Math.toRadians(205 + Math.floorMod(flightIndex, 6) * 25 + pulse * 5);
                    int radiusX = Math.max(100, Math.min(220, runwayW / 5));
                    int radiusY = 85 + Math.floorMod(flightIndex, 3) * 27;
                    x = runwayX + runwayW / 2 + (int) (Math.cos(angle) * radiusX);
                    y = runwayY - 65 + (int) (Math.sin(angle) * radiusY);
                } else if (state.contains("LANDING") || state.contains("TAKING OFF") || state.contains("TAKING_OFF") || state.contains("RUNWAY")) {
                    double travel = (progress / 100.0 + pulse * 0.08) % 1.0;
                    x = runwayX + 28 + (int) (travel * Math.max(1, runwayW - 56));
                    y = runwayY + runwayH / 2 + (int) (Math.sin(tick * 2 + flightIndex) * 4);
                } else if (state.contains("TAXIING TO GATE")) {
                    int gi = Math.max(0, Math.min(2, gate - 1));
                    double t = Math.min(1.0, progress / 100.0);
                    x = runwayX + runwayW / 2 + (int) ((gateX[gi] + gateWidth / 2 - (runwayX + runwayW / 2)) * t);
                    y = runwayY + runwayH + 20 + (int) ((gateY + 22 - (runwayY + runwayH + 20)) * t);
                } else if (state.contains("GATE") || state.contains("DISEMBARK") || state.contains("CLEAN") || state.contains("SUPPL") || state.contains("REFUEL") || state.contains("BOARDING")) {
                    int gi = Math.max(0, Math.min(2, gate - 1));
                    x = gateX[gi] + gateWidth / 2 + (int) (Math.sin(tick + flightIndex) * 3);
                    y = gateY + 30;
                } else if (state.contains("WAITING FOR DEPARTURE") || state.contains("TAXIING TO RUNWAY")) {
                    int gi = Math.max(0, Math.min(2, gate - 1));
                    double t = (progress / 100.0 + pulse * 0.06) % 1.0;
                    x = gateX[gi] + gateWidth / 2 + (int) ((runwayX + runwayW / 2 - (gateX[gi] + gateWidth / 2)) * t);
                    y = gateY - (int) ((gateY - (runwayY + runwayH + 22)) * t);
                } else {
                    x = runwayX + 75 + Math.floorMod(flightIndex, 6) * Math.max(45, runwayW / 9);
                    y = runwayY - 55 - Math.floorMod(flightIndex, 3) * 24;
                }

                x = Math.max(28, Math.min(w - 100, x));
                y = Math.max(32, Math.min(h - 35, y));
                int glow = 15 + (int) (pulse * 5);
                g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 22));
                g2.fillOval(x - glow * 2, y - glow * 2, glow * 4, glow * 4);
                g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 55));
                g2.fillOval(x - glow, y - glow, glow * 2, glow * 2);
                g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 130));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawOval(x - glow, y - glow, glow * 2, glow * 2);
                drawPlane(g2, x, y, emergency ? 5 : Math.floorMod(flightIndex, 5));

                g2.setFont(new Font("Consolas", Font.BOLD, 10));
                g2.setColor(emergency ? RED : WHITE);
                g2.drawString(flight, x + 17, y - 8);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 8));
                g2.setColor(accent);
                String shortState = state.length() > 17 ? state.substring(0, 17) : state;
                g2.drawString(shortState, x + 17, y + 5);
                if (emergency) {
                    g2.setColor(RED);
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
                    g2.drawString("! PRIORITY", x + 17, y + 17);
                }
                lane++;
            }
        }

        private void drawPlane(
            Graphics2D g2,
            int x,
            int y,
            int index
        ) {

            Color c =
                    index == 5
                    ?
                    RED
                    :
                    (
                        index % 2 == 0
                        ?
                        CYAN
                        :
                        BLUE
                    );

            g2.setColor(
                new Color(
                    c.getRed(),
                    c.getGreen(),
                    c.getBlue(),
                    55
                )
            );

            g2.fillOval(
                x - 10,
                y - 10,
                20,
                20
            );

            g2.setColor(c);

            g2.fillRoundRect(
                x - 10,
                y - 2,
                20,
                5,
                4,
                4
            );

            g2.fillRect(
                x - 2,
                y - 9,
                5,
                18
            );

            g2.fillRect(
                x + 6,
                y - 5,
                5,
                10
            );
        }
    }

    // =========================================================
    // CUSTOM GRADIENT PANEL
    // =========================================================

    private static class GradientPanel
            extends JPanel {

        private static final long
                serialVersionUID = 1L;

        private final Color top;

        private final Color bottom;

        GradientPanel(
            Color top,
            Color bottom
        ) {

            this.top = top;

            this.bottom = bottom;

            setOpaque(false);
        }

        @Override
        protected void paintComponent(
            Graphics g
        ) {

            Graphics2D g2 =
                    (Graphics2D)
                    g.create();

            g2.setRenderingHint(
                RenderingHints
                    .KEY_ANTIALIASING,
                RenderingHints
                    .VALUE_ANTIALIAS_ON
            );

            g2.setPaint(
                new GradientPaint(
                    0,
                    0,
                    top,
                    0,
                    getHeight(),
                    bottom
                )
            );

            g2.fillRect(
                0,
                0,
                getWidth(),
                getHeight()
            );

            g2.dispose();

            super.paintComponent(g);
        }
    }

    // =========================================================
    // DARK COMBO BOX
    // =========================================================

    private static class DarkComboRenderer
            extends JLabel
            implements ListCellRenderer<String> {

        private static final long
                serialVersionUID = 1L;

        DarkComboRenderer() {

            setOpaque(true);

            setBorder(
                new EmptyBorder(
                    6,
                    9,
                    6,
                    9
                )
            );

            setFont(
                new Font(
                    "Segoe UI",
                    Font.BOLD,
                    11
                )
            );
        }

        @Override
        public Component
        getListCellRendererComponent(
            javax.swing.JList<? extends String> list,
            String value,
            int index,
            boolean selected,
            boolean focused
        ) {

            setText(
                value == null
                ?
                ""
                :
                value
            );

            setForeground(WHITE);

            setBackground(
                selected
                ?
                new Color(
                    29,
                    65,
                    94
                )
                :
                new Color(
                    13,
                    25,
                    40
                )
            );

            return this;
        }
    }

    private static class DarkComboUI
            extends BasicComboBoxUI {

        @Override
        protected JButton
        createArrowButton() {

            JButton button =
                    new JButton("▼");

            button.setForeground(
                CYAN
            );

            button.setBackground(
                new Color(
                    13,
                    25,
                    40
                )
            );

            button.setBorder(null);

            button.setFocusPainted(false);

            return button;
        }
    }

    // =========================================================
    // REFLECTION HELPERS
    // =========================================================

    private static Object invokeNoArg(
        Object target,
        String... names
    ) {

        if (target == null) {
            return null;
        }

        for (
            String name :
            names
        ) {

            try {

                Method method =
                        findMethod(
                            target.getClass(),
                            name
                        );

                if (method != null) {

                    method.setAccessible(true);

                    return method.invoke(
                        target
                    );
                }

            } catch (Exception ignored) {
            }
        }

        return null;
    }

    private static Object readValue(
        Object target,
        String... names
    ) {

        if (target == null) {
            return null;
        }

        for (
            String name :
            names
        ) {

            Object methodValue =
                    invokeNoArg(
                        target,
                        name
                    );

            if (
                methodValue != null
            ) {

                return methodValue;
            }

            Object fieldValue =
                    readField(
                        target,
                        name
                    );

            if (
                fieldValue != null
            ) {

                return fieldValue;
            }
        }

        return null;
    }

    private static Object readField(
        Object target,
        String name
    ) {

        Class<?> type =
                target.getClass();

        while (
            type != null
        ) {

            try {

                Field field =
                        type.getDeclaredField(
                            name
                        );

                field.setAccessible(true);

                return field.get(
                    target
                );

            } catch (
                NoSuchFieldException ex
            ) {

                type =
                    type.getSuperclass();

            } catch (Exception ex) {

                return null;
            }
        }

        return null;
    }

    private static Method findMethod(
        Class<?> type,
        String name
    ) {

        Class<?> current =
                type;

        while (
            current != null
        ) {

            try {

                return current.getDeclaredMethod(
                    name
                );

            } catch (
                NoSuchMethodException ex
            ) {

                current =
                    current.getSuperclass();
            }
        }

        try {

            return type.getMethod(
                name
            );

        } catch (
            NoSuchMethodException ex
        ) {

            return null;
        }
    }

    private static Object invoke(
        Object target,
        String methodName,
        Class<?>[] types,
        Object[] args
    ) {

        if (target == null) {
            return null;
        }

        try {

            Method method =
                    target.getClass()
                        .getMethod(
                            methodName,
                            types
                        );

            method.setAccessible(true);

            return method.invoke(
                target,
                args
            );

        } catch (Exception ex) {

            return null;
        }
    }

    private static int asInt(
        Object value
    ) {

        if (
            value instanceof Number
        ) {

            return
                ((Number) value)
                .intValue();
        }

        if (value == null) {
            return 0;
        }

        try {

            return Integer.parseInt(
                String.valueOf(
                    value
                )
            );

        } catch (Exception ex) {

            return 0;
        }
    }

    private static long asLong(
        Object value
    ) {

        if (
            value instanceof Number
        ) {

            return
                ((Number) value)
                .longValue();
        }

        if (value == null) {
            return 0;
        }

        try {

            return Long.parseLong(
                String.valueOf(
                    value
                )
            );

        } catch (Exception ex) {

            return 0;
        }
    }

    private static double asDouble(
        Object value
    ) {

        if (
            value instanceof Number
        ) {

            return
                ((Number) value)
                .doubleValue();
        }

        if (value == null) {
            return 0;
        }

        try {

            return Double.parseDouble(
                String.valueOf(
                    value
                )
            );

        } catch (Exception ex) {

            return 0;
        }
    }

    private static boolean asBoolean(
        Object value
    ) {

        if (
            value instanceof Boolean
        ) {

            return
                (Boolean) value;
        }

        if (value == null) {
            return false;
        }

        return Boolean.parseBoolean(
            String.valueOf(
                value
            )
        );
    }

    private static String stringValue(
        Object value
    ) {

        if (value == null) {
            return null;
        }

        String result =
                String.valueOf(
                    value
                );

        if (
            result.equalsIgnoreCase(
                "null"
            )
        ) {

            return null;
        }

        return result;
    }

    private static String cleanException(
        Exception ex
    ) {

        Throwable cause =
                ex.getCause();

        if (cause != null) {
            return cause.toString();
        }

        return ex.toString();
    }

    // =========================================================
    // MAIN
    // =========================================================

    public static void main(
        String[] args
    ) {

        Thread.currentThread()
            .setName(
                "Main-Simulation"
            );

        try {

            UIManager.setLookAndFeel(
                UIManager
                    .getSystemLookAndFeelClassName()
            );

        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(
            () -> {

                AirportDashboard dashboard =
                        new AirportDashboard();

                dashboard.setVisible(true);
            }
        );
    }
}