import java.awt.*;
import javax.swing.*;
import move.ObjectByKey;
// 그림자 클래스 : 캐릭터를 쫓아오는 추격자 (유령이라 벽을 통과함)
public class Shadow
{
	int x, y;
	Image image;
	public Shadow( int x, int y, final String imagePath ) {
		this.x = x;
		this.y = y;
		this.image = new ImageIcon( imagePath + "shadow.png" ).getImage();
	}
	// 캐릭터 쪽으로 한 칸 다가가기 : 더 멀리 떨어진 방향으로 먼저
	public void follow( int px, int py ) {
		if ( Math.abs( px - x ) > Math.abs( py - y ) )
			x += ( px > x ) ? 1 : -1;
		else if ( py != y )
			y += ( py > y ) ? 1 : -1;
	}
	// 캐릭터를 잡았는지 확인
	public boolean catches( int px, int py ) {
		return ( x == px ) && ( y == py );
	}
	// 그림자 그리기
	public void paint( Graphics g ) {
		g.drawImage( image, x*ObjectByKey.IMGSIZE, y*ObjectByKey.IMGSIZE, ObjectByKey.IMGSIZE, ObjectByKey.IMGSIZE, null );
	}
}
