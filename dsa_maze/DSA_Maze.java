package com.mycompany.dsa_maze;

import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.Timer;

public class DSA_Maze extends JPanel {
    
    private final Color bunnyCellColor = new Color(180, 180, 180); 
    private final Color bunnyCellOutline = new Color(80, 80, 80);    
    private Image backgroundImage;
    private Image bunnyLeft;
    private Image rabbitImg;
    private Image currentBunny;
    private Image carrotImg;
    private boolean isHopping = false;
    private Point hopStart, hopEnd;
    private double hopProgress = 0.0;
    private Timer hopTimer;
    private int rows = 15;
    private int cols = 20;
    private static final int CELL_SIZE = 50;
    private int[][] maze;
    private final Point start = new Point(1, 1);
    private Point end;                           // fixed at bottom-right
    private Point player;
    private final Stack<Point> playerPath = new Stack<>();
    private final Deque<Point> solution = new ArrayDeque<>();
    private final Set<Point> visited = new HashSet<>();
    private final Map<Point, Point> parent = new HashMap<>();
    private boolean solving = false;
    private Timer solverTimer;
    private boolean isDFS = true;
    private String solverType = "DFS";
    private JFrame frame;
    
    
    public DSA_Maze() {
        solverTimer = new Timer(80, e -> solveStep());
        
        generateRandomMaze();                    
        rabbitImg = new ImageIcon("C:\\Users\\Acer\\OneDrive\\Desktop\\FILES NI JEFF\\dsa_maze/rabbit.png").getImage();
        carrotImg = new ImageIcon("C:\\Users\\Acer\\OneDrive\\Desktop\\FILES NI JEFF\\dsa_maze/carrot.png").getImage();
        backgroundImage = new ImageIcon("C:\\Users\\Acer\\OneDrive\\Desktop\\FILES NI JEFF\\dsa_maze/background.png").getImage();
        bunnyLeft = new ImageIcon("C:\\Users\\Acer\\OneDrive\\Desktop\\FILES NI JEFF\\dsa_maze/rabbitleft.png").getImage();
        currentBunny = rabbitImg; //default right looking bunny
        resetPlayer();
        //hop anim sa rabbit 
        hopTimer = new Timer(15, e -> {
        hopProgress += 0.07;
        if (hopProgress >= 1.0) {
            hopProgress = 1.0;
            isHopping = false;
            hopTimer.stop();
            player = new Point(hopEnd);
            repaint();
            checkWin();
        }
        repaint();
        });
       

        setBackground(Color.DARK_GRAY);
        setFocusable(true);
        setLayout(new BorderLayout());

        createControlPanel();

        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (solving) return;
                int dx = 0, dy = 0;
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_UP,    KeyEvent.VK_W -> dy = -1;
                    case KeyEvent.VK_DOWN,  KeyEvent.VK_S -> dy =  1;
                    case KeyEvent.VK_LEFT,  KeyEvent.VK_A -> dx = -1;
                    case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> dx =  1;
                    
                    
                }
                if (dx < 0) currentBunny = bunnyLeft;
                if (dx > 0) currentBunny = rabbitImg;


                 if ((dx != 0 || dy != 0) && !isHopping){
                    Point np = new Point(player.x + dy, player.y + dx);
                    if (isValidMove(np)) {
                        playerPath.push(new Point(player));
                        hopStart = new Point(player);
                        hopEnd = new Point(np);
                        hopProgress = 0.0;
                        isHopping = true;
                        hopTimer.start();
                    }
                }
            }
        });

        frame = new JFrame("Maze Navigator – Fixed Goal + DFS/BFS");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(this);
        frame.pack();
        frame.setMinimumSize(new Dimension(900, 700));
        frame.setSize(1000, 800);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        requestFocusInWindow();

        frame.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { repaint(); }
        });
    }

    private void createControlPanel() {
        removeAll();
        JPanel controlPanel = new JPanel();
        controlPanel.setLayout(new BoxLayout(controlPanel, BoxLayout.Y_AXIS));
        controlPanel.setBackground(Color.LIGHT_GRAY);
        controlPanel.setBorder(BorderFactory.createEmptyBorder(15,15,15,15));

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.CENTER,15,10));
        buttonRow.setBackground(Color.LIGHT_GRAY);

        JButton randomizeBtn  = new JButton("Randomize Maze");
        JButton setSizeBtn    = new JButton("Set Size");
        JButton solveDFSBtn   = new JButton("Solve (DFS)");
        JButton solveBFSBtn   = new JButton("Solve (BFS)");
        JButton resetBtn      = new JButton("Reset");
        JButton clearBtn      = new JButton("Clear Path");

        randomizeBtn.addActionListener(e -> generateRandomMazeAndReset());
        setSizeBtn.addActionListener(e -> promptForSizeAndGenerate());
        solveDFSBtn.addActionListener(e -> { isDFS = true;  solverType = "DFS"; startSolving(); });
        solveBFSBtn.addActionListener(e -> { isDFS = false; solverType = "BFS"; startSolving(); });
        resetBtn.addActionListener(e -> resetPlayer());
        clearBtn.addActionListener(e -> { solution.clear(); repaint(); });

        JButton[] buttons = {randomizeBtn, setSizeBtn, solveDFSBtn, solveBFSBtn, resetBtn, clearBtn};
        for (JButton b : buttons) {
            b.setPreferredSize(new Dimension(140,40));
            b.setBackground(new Color(70,130,180));
            b.setForeground(Color.WHITE);
            b.setFocusPainted(false);
            b.setFont(new Font("Arial", Font.BOLD, 12));
            buttonRow.add(b);
        }

        JLabel instr = new JLabel(
            "<html><center><b>WASD / Arrows</b> to move | <b>Green=Start</b> | <b>Red=Goal</b> | <b>Blue=You</b> | <b>Yellow=Solution</b></center></html>",
            SwingConstants.CENTER);
        instr.setAlignmentX(Component.CENTER_ALIGNMENT);
        instr.setForeground(Color.BLUE.darker());
        instr.setFont(new Font("Arial", Font.BOLD, 13));

        controlPanel.add(buttonRow);
        controlPanel.add(Box.createVerticalStrut(10));
        controlPanel.add(instr);
        add(controlPanel, BorderLayout.SOUTH);
        revalidate();
        repaint();
    }

    private void resizeWindowToFitMaze() {
        int width  = cols * CELL_SIZE + 100;
        int height = rows * CELL_SIZE + 220;
        setPreferredSize(new Dimension(width, height));
        frame.setSize(width, height);
        frame.setLocationRelativeTo(null);
        createControlPanel();
    }

    // maze generation
    private void generateRandomMaze() {
        maze = new int[rows][cols];
        for (int i = 0; i < rows; i++) Arrays.fill(maze[i], 1);

        Stack<Point> stack = new Stack<>();
        Point cur = new Point(1,1);
        maze[1][1] = 0;
        Random rnd = new Random();

        while (true) {
            List<Point> nb = getUnvisitedNeighbors(cur);
            if (!nb.isEmpty()) {
                stack.push(cur);
                Point nxt = nb.get(rnd.nextInt(nb.size()));
                removeWallBetween(cur, nxt);
                maze[nxt.x][nxt.y] = 0;
                cur = nxt;
            } else if (!stack.isEmpty()) {
                cur = stack.pop();
            } else break;
        }

        // Fixed goal at bottom-right (always open and reachable)
        end = new Point(rows - 2, cols - 2);
        maze[end.x][end.y] = 0;
    }

    private void generateRandomMazeAndReset() {
        generateRandomMaze();
        resetPlayer();
        resizeWindowToFitMaze();
        // Silent – no pop-up
    }

    private void promptForSizeAndGenerate() {
        String rowStr = JOptionPane.showInputDialog(this, "Enter number of rows (5-50):", rows);
        if (rowStr != null) {
            try {
                int r = Integer.parseInt(rowStr);
                if (r >= 5 && r <= 50) {
                    if (r % 2 == 0) r++;  //odd force row
                    rows = r;
                }
            } catch (Exception ex) {}
        }

        String colStr = JOptionPane.showInputDialog(this, "Enter number of columns (5-50):", cols);
        if (colStr != null) {
            try {
                int c = Integer.parseInt(colStr);
                if (c >= 5 && c <= 50) {
                    if (c % 2 == 0) c++;   //odd force col
                    cols = c;
                }
            } catch (Exception ex) {}
        }

        generateRandomMaze();
        resetPlayer();
        resizeWindowToFitMaze();
        JOptionPane.showMessageDialog(this, "Maze size updated!", "Size Changed", JOptionPane.INFORMATION_MESSAGE);
    }

    //code logic
    private List<Point> getUnvisitedNeighbors(Point p) {
        List<Point> list = new ArrayList<>();
        int[][] d = {{-2,0},{2,0},{0,-2},{0,2}};
        for (int[] dir : d) {
            Point n = new Point(p.x + dir[0], p.y + dir[1]);
            if (isValidCell(n) && maze[n.x][n.y] == 1) list.add(n);
        }
        return list;
    }

    private void removeWallBetween(Point a, Point b) {
        //bounds check future path
        int wx = (a.x + b.x) / 2;
        int wy = (a.y + b.y) / 2;
        maze[wx][wy] = 0;
    }

    private boolean isValidCell(Point p) {
        //boundscheckkkkk cell
        return p.x > 0 && p.x < rows - 1 && p.y > 0 && p.y < cols - 1;
    }

    private void resetPlayer() {
        player = new Point(start);
        playerPath.clear();
        solution.clear();
        visited.clear();
        parent.clear();
        solving = false;
        if (solverTimer != null) solverTimer.stop();
        repaint();
    }

    private boolean isValidMove(Point p) {
        return p.x >= 0 && p.x < rows //forda  row
        && p.y >= 0 && p.y < cols   //forda  column
        && maze[p.x][p.y] == 0; //forda  openclose
    }

    private void checkWin() {
        if (player.equals(end)) {
            solverTimer.stop();
            solving = false;
            JOptionPane.showMessageDialog(this,
                String.format("YOU WIN!\nSteps: %d", playerPath.size() + 1),
                "Victory!", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void startSolving() {
        if (solving) return;

        solving = true;
        playerPath.clear();
        solution.clear();
        visited.clear();
        parent.clear();

        // forda both
        solution.addLast(start);
        visited.add(start);
        parent.put(start, null);

        solverTimer.start();
        repaint();
    }

    private void solveStep() {
        if (solution.isEmpty()) {
            endSolving("No solution found!");
            return;
        }

        
        Point cur = solution.removeFirst();
        player = cur;

        if (cur.equals(end)) {
            reconstructSolution();
            endSolving(solverType + " Solution Found!");
            return;
        }

        int[][] dirs = {{-1,0},{1,0},{0,-1},{0,1}};

        for (int[] d : dirs) {
            Point nxt = new Point(cur.x + d[0], cur.y + d[1]);

            if (isValidMove(nxt) && !visited.contains(nxt)) {
                visited.add(nxt);
                parent.put(nxt, cur);

                if (isDFS) {
                    solution.addFirst(nxt);   // DFS = stack
                } else {
                    solution.addLast(nxt);    // BFS = queue
                }
            }
        }

        repaint();
    }
    
    private void endSolving(String msg) {
        solverTimer.stop();
        solving = false;
        JOptionPane.showMessageDialog(this, msg, solverType + " Solver", JOptionPane.INFORMATION_MESSAGE);
        repaint();
    }

    private void reconstructSolution() {
        solution.clear();
        Point p = end;
        while (p != null) {
            solution.addFirst(p);
            p = parent.get(p);
        }
    }


    // design and the likes.
    @Override
    protected void paintComponent(Graphics g) {
    super.paintComponent(g);
    Graphics2D g2 = (Graphics2D) g;
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (backgroundImage != null) {
            g2.drawImage(backgroundImage, 0, 0, getWidth(), getHeight(), this);
        }

        int cellSize = CELL_SIZE;
        int offsetX = (getWidth() - cols * cellSize) / 2;  
        int offsetY = (getHeight() - 120 - rows * cellSize) / 2;

        // Draw maze tiles
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                int x = offsetX + j * cellSize;
                int y = offsetY + i * cellSize;
               // Default cell color
            Color cellColor = (maze[i][j] == 1) ? new Color(35,35,45) : Color.WHITE;

           //highlight bunny
            if (player.x == i && player.y == j) {
                cellColor = bunnyCellColor;
            }

            g2.setColor(cellColor);
            g2.fillRect(x, y, cellSize, cellSize);

            // Outline cell based on bunny
            if (player.x == i && player.y == j) {
                g2.setColor(bunnyCellOutline);
                g2.setStroke(new BasicStroke(3));
                g2.drawRect(x, y, cellSize, cellSize);
            }


                Point cell = new Point(i, j);
                if (playerPath.contains(cell)) {
                    g2.setColor(new Color(100,180,255,140));
                    g2.fillRect(x+1, y+1, cellSize-2, cellSize-2);
                }
                if (solution.contains(cell)) {
                    g2.setColor(new Color(255,215,0,180));
                    g2.fillRect(x+1, y+1, cellSize-2, cellSize-2);
                }
            }
        }

        int iconSize = cellSize - 8;

        // start point
        g2.setColor(new Color(0,180,0));
        g2.fillOval(offsetX + start.y * cellSize + 4,
                    offsetY + start.x * cellSize + 4,
                    iconSize, iconSize);

        // carrot image end
        g2.drawImage(carrotImg,
            offsetX + end.y * cellSize + 4,
            offsetY + end.x * cellSize + 4,
            iconSize, iconSize, this);

        
        // RABBIT HOP ANIMATION
      
        double drawXCell = player.y;
        double drawYCell = player.x;
        double hopOffsetY = 0;

        if (isHopping && hopStart != null && hopEnd != null) {
            double t = hopProgress;

            drawXCell = hopStart.y + (hopEnd.y - hopStart.y) * t;
            drawYCell = hopStart.x + (hopEnd.x - hopStart.x) * t;

            // Parabolic hop arc
            double jumpHeight = cellSize * 0.3;
            hopOffsetY = -4 * jumpHeight * t * (1 - t);
        }

        int drawX = offsetX + (int)(drawXCell * cellSize) + 4;
        int drawY = offsetY + (int)(drawYCell * cellSize) + 4 + (int)hopOffsetY;

        
        int px = offsetX + player.y * cellSize + 4;
        int py = offsetY + player.x * cellSize + 4;

        g2.drawImage(currentBunny, drawX, drawY, iconSize, iconSize, this);
                // Draw grid lines
        g2.setColor(new Color(60,60,70));
        g2.setStroke(new BasicStroke(1));
        for (int i = 0; i <= rows; i++)
            g2.drawLine(offsetX, offsetY + i * cellSize, offsetX + cols * cellSize, offsetY + i * cellSize);
        for (int j = 0; j <= cols; j++)
            g2.drawLine(offsetX + j * cellSize, offsetY, offsetX + j * cellSize, offsetY + rows * cellSize);
    }

    public static void main(String[] args) {
      //  SwingUtilities.invokeLater(DSA_Maze::new);
       GraphicsDevice device = GraphicsEnvironment
            .getLocalGraphicsEnvironment()
            .getDefaultScreenDevice();

    JFrame frame = new JFrame();
    frame.setUndecorated(true);
    frame.setResizable(false);

    frame.add(new DSA_Maze());  // your maze panel

    device.setFullScreenWindow(frame);

    }
}