import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class Onclass_algorithm_0429_2 {

    public static void main(String[] args) {
        int INF = 999999;
        String inputFileName = "input.jpg";
        String outputFileName = "output_better.jpg"; // 輸出效果更好的漸層圖

        try {
            System.out.println("正在讀取圖片: " + inputFileName + " ...");
            BufferedImage inputImage = ImageIO.read(new File(inputFileName));
            
            if (inputImage == null) return;

            int width = inputImage.getWidth();
            int height = inputImage.getHeight();
            
            // ---------------------------------------------------------
            // 階段 1: 基礎邊緣偵測 (Sobel)
            // ---------------------------------------------------------
            System.out.println("階段 1: 擷取初始邊緣點...");
            int[][] grayImage = new int[height][width];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    Color c = new Color(inputImage.getRGB(x, y));
                    grayImage[y][x] = (c.getRed() + c.getGreen() + c.getBlue()) / 3;
                }
            }

            List<Point> edgePoints = new ArrayList<>();
            int edgeThreshold = 500; // 稍微放寬門檻，讓 SC 來過濾
            for (int y = 1; y < height - 1; y++) {
                for (int x = 1; x < width - 1; x++) {
                    int gx = (grayImage[y-1][x+1] + 2*grayImage[y][x+1] + grayImage[y+1][x+1]) -
                             (grayImage[y-1][x-1] + 2*grayImage[y][x-1] + grayImage[y+1][x-1]);
                    int gy = (grayImage[y-1][x-1] + 2*grayImage[y-1][x] + grayImage[y-1][x+1]) -
                             (grayImage[y+1][x-1] + 2*grayImage[y+1][x] + grayImage[y+1][x+1]);
                    
                    int magnitude = (int) Math.sqrt(gx * gx + gy * gy);
                    if (magnitude > edgeThreshold) {
                        edgePoints.add(new Point(x, y));
                    }
                }
            }

            // ---------------------------------------------------------
            // 階段 2: 使用 Shape Context 過濾雜訊
            // ---------------------------------------------------------
            System.out.println("階段 2: 正在使用 Shape Context 過濾木紋雜訊 (可能需要幾秒鐘)...");
            int[][] D = new int[height][width];
            
            // 先把整張圖的距離預設為無限大
            for(int y=0; y<height; y++) {
                for(int x=0; x<width; x++) {
                    D[y][x] = INF;
                }
            }

            double maxRadius = 30.0; // 只看局部 30 像素內的形狀
            int keptPoints = 0;

            for (Point p : edgePoints) {
                // 計算簡化的 Shape Context
                int neighborCount = 0;
                for (Point other : edgePoints) {
                    if (p.x == other.x && p.y == other.y) continue;
                    double dist = Math.sqrt(Math.pow(p.x - other.x, 2) + Math.pow(p.y - other.y, 2));
                    if (dist < maxRadius) {
                        neighborCount++;
                    }
                }

                // 過濾條件：如果這個邊緣點周圍太孤立 (小於 5 個點)，就判定為木頭紋理雜訊，丟棄！
                // 如果周圍有很多點，代表它是真實的物體邊緣 (鍵盤、眼鏡)，保留！
                if (neighborCount > 5) {
                    D[p.y][p.x] = 0; // 保留為特徵點
                    keptPoints++;
                }
            }
            System.out.println("原始邊緣點: " + edgePoints.size() + " -> SC過濾後保留: " + keptPoints);

            // ---------------------------------------------------------
            // 階段 3: 執行 DP (Distance Transform)
            // ---------------------------------------------------------
            System.out.println("階段 3: 正在對過濾後的乾淨邊緣執行 2D Distance Transform...");
            distanceTransform2D(D, INF);

            // ---------------------------------------------------------
            // 階段 4: 輸出成漸層圖片
            // ---------------------------------------------------------
            System.out.println("階段 4: 產生並儲存結果圖片: " + outputFileName + " ...");
            saveDistanceMapAsImage(D, width, height, outputFileName);
            
            System.out.println("處理完成！");

        } catch (IOException e) {
            System.out.println("發生錯誤: " + e.getMessage());
        }
    }

    // --- DP 演算法 ---
    public static void distanceTransform2D(int[][] D, int INF) {
        int rows = D.length;
        int cols = D[0].length;

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (r > 0 && D[r-1][c] != INF) D[r][c] = Math.min(D[r][c], D[r-1][c] + 1);
                if (c > 0 && D[r][c-1] != INF) D[r][c] = Math.min(D[r][c], D[r][c-1] + 1);
            }
        }
        for (int r = rows - 1; r >= 0; r--) {
            for (int c = cols - 1; c >= 0; c--) {
                if (r < rows - 1 && D[r+1][c] != INF) D[r][c] = Math.min(D[r][c], D[r+1][c] + 1);
                if (c < cols - 1 && D[r][c+1] != INF) D[r][c] = Math.min(D[r][c], D[r][c+1] + 1);
            }
        }
    }

    // --- 儲存圖片 ---
    public static void saveDistanceMapAsImage(int[][] D, int width, int height, String outputFileName) throws IOException {
        int maxDist = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (D[y][x] > maxDist && D[y][x] != 999999) maxDist = D[y][x];
            }
        }
        if (maxDist == 0) maxDist = 1; 

        BufferedImage outputImg = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int intensity = (int) (((double) D[y][x] / maxDist) * 255);
                intensity = Math.max(0, Math.min(255, intensity));
                Color newColor = new Color(intensity, intensity, intensity);
                outputImg.setRGB(x, y, newColor.getRGB());
            }
        }
        ImageIO.write(outputImg, "jpg", new File(outputFileName));
    }
}