import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class Onclass_algorithm_0429_1 {

    public static void main(String[] args) {
        int INF = 999999;
        String inputFileName = "input.jpg";
        String outputFileName = "output.jpg";

        try {
            System.out.println("正在讀取圖片: " + inputFileName + " ...");
            BufferedImage inputImage = ImageIO.read(new File(inputFileName));
            
            if (inputImage == null) {
                System.out.println("找不到圖片！");
                return;
            }

            int width = inputImage.getWidth();
            int height = inputImage.getHeight();
            int[][] D = new int[height][width];

            System.out.println("步驟 1: 正在執行 Sobel 邊緣偵測 (擷取特徵點)...");
            // 將影像轉為灰階陣列
            int[][] grayImage = new int[height][width];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    Color c = new Color(inputImage.getRGB(x, y));
                    grayImage[y][x] = (c.getRed() + c.getGreen() + c.getBlue()) / 3;
                }
            }

            

            // 使用 Sobel 運算子尋找邊緣
            int edgeThreshold = 610; // 邊緣強度門檻，可以依據你的照片調整大小 (數值越小抓到的線條越多)
            for (int y = 1; y < height - 1; y++) {
                for (int x = 1; x < width - 1; x++) {
                    int gx = (grayImage[y-1][x+1] + 2*grayImage[y][x+1] + grayImage[y+1][x+1]) -
                             (grayImage[y-1][x-1] + 2*grayImage[y][x-1] + grayImage[y+1][x-1]);
                    int gy = (grayImage[y-1][x-1] + 2*grayImage[y-1][x] + grayImage[y-1][x+1]) -
                             (grayImage[y+1][x-1] + 2*grayImage[y+1][x] + grayImage[y+1][x+1]);
                    
                    int magnitude = (int) Math.sqrt(gx * gx + gy * gy);
                    
                    // 如果是大於門檻的邊緣，設為特徵點 (距離為0)，否則設為 INF
                    if (magnitude > edgeThreshold) {
                        D[y][x] = 0;   
                    } else {
                        D[y][x] = INF; 
                    }
                }
            }

            // 處理圖片最外圍的一圈邊界 (直接設為非特徵點)
            for (int x = 0; x < width; x++) { D[0][x] = INF; D[height-1][x] = INF; }
            for (int y = 0; y < height; y++) { D[y][0] = INF; D[y][width-1] = INF; }

            System.out.println("步驟 2: 正在執行 2D Distance Transform (DP)...");
            distanceTransform2D(D, INF);

            System.out.println("步驟 3: 正在產生並儲存結果圖片: " + outputFileName + " ...");
            saveDistanceMapAsImage(D, width, height, outputFileName);
            
            System.out.println("處理完成！");

        } catch (IOException e) {
            System.out.println("發生錯誤: " + e.getMessage());
        }
    }

    public static void distanceTransform2D(int[][] D, int INF) {
        int rows = D.length;
        int cols = D[0].length;

        // Forward pass
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (r > 0 && D[r-1][c] != INF) D[r][c] = Math.min(D[r][c], D[r-1][c] + 1);
                if (c > 0 && D[r][c-1] != INF) D[r][c] = Math.min(D[r][c], D[r][c-1] + 1);
            }
        }

        // Backward pass
        for (int r = rows - 1; r >= 0; r--) {
            for (int c = cols - 1; c >= 0; c--) {
                if (r < rows - 1 && D[r+1][c] != INF) D[r][c] = Math.min(D[r][c], D[r+1][c] + 1);
                if (c < cols - 1 && D[r][c+1] != INF) D[r][c] = Math.min(D[r][c], D[r][c+1] + 1);
            }
        }
    }

    public static void saveDistanceMapAsImage(int[][] D, int width, int height, String outputFileName) throws IOException {
        int maxDist = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (D[y][x] > maxDist && D[y][x] != 999999) { // 排除絕對到不了的死角
                    maxDist = D[y][x];
                }
            }
        }
        if (maxDist == 0) maxDist = 1; 

        BufferedImage outputImg = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                // 距離越近(0)越黑，越遠越白
                int intensity = (int) (((double) D[y][x] / maxDist) * 255);
                intensity = Math.max(0, Math.min(255, intensity));
                
                Color newColor = new Color(intensity, intensity, intensity);
                outputImg.setRGB(x, y, newColor.getRGB());
            }
        }
        ImageIO.write(outputImg, "jpg", new File(outputFileName));
    }
}