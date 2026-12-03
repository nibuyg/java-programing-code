import java.awt.*;
import java.util.Random;
// 놀람 연출 : 화면 흔들림, 번쩍임, 불 깜빡임, 글리치, 가짜 오류창
// 시간은 프레임 수로 셈 (1프레임 = 0.025초, 40프레임 = 1초)
public class Effect
{
	protected int shake = 0, flash = 0, flicker = 0, glitch = 0, error = 0;
	protected String errorCard = "";       // 가짜 오류창이 끝나면 보여줄 카드
	protected Random random = new Random();

	// 연출 시작 : shake 흔들림, flash 빨간 번쩍임, flicker 불 깜빡임, glitch 지지직, slam 문 쾅
	public void start( String name ) {
		switch( name ) {
		case "shake":   shake = 16; break;
		case "flash":   flash = 8; break;
		case "flicker": flicker = 36; Sound.play( "flicker.wav" ); break;
		case "glitch":  glitch = 24; Sound.play( "glitch.wav" ); break;
		case "slam":    shake = 20; Sound.play( "slam.wav" ); break;
		}
	}
	// 가짜 오류창 : 2초쯤 멈춘 척하다가 지지직거리고 카드로
	public void startError( String card ) {
		error = 100;
		errorCard = card;
		Sound.stopMusic();
		Sound.play( "error.wav" );
	}
	public boolean errorRunning() {
		return error > 0;
	}
	// 한 프레임 지나감 : 가짜 오류창이 끝나는 순간 보여줄 카드 이름을 돌려줌 (아니면 "")
	public String tick() {
		if ( shake > 0 )   shake--;
		if ( flash > 0 )   flash--;
		if ( flicker > 0 ) flicker--;
		if ( glitch > 0 )  glitch--;
		if ( error > 0 ) {
			error--;
			if ( error == 24 )
				start( "glitch" );
			if ( error == 0 )
				return errorCard;
		}
		return "";
	}
	// 흔들림 중이면 화면을 옮길 거리 (-8 ~ 8 픽셀)
	public int shakeX() { return ( shake > 0 ) ? random.nextInt( 17 ) - 8 : 0; }
	public int shakeY() { return ( shake > 0 ) ? random.nextInt( 17 ) - 8 : 0; }

	// 화면 위에 덮어 그리기 (맵과 대화창을 다 그린 뒤)
	public void paint( Graphics g, int width, int height ) {
		// 불 깜빡임 : 정해진 순간에만 불이 꺼짐 (꺼짐 - 켜짐 - 꺼짐 - 켜짐 - 길게 꺼짐 - 켜짐)
		if ( ( ( flicker > 30 ) && ( flicker <= 34 ) ) || ( ( flicker > 22 ) && ( flicker <= 25 ) ) || ( ( flicker > 6 ) && ( flicker <= 16 ) ) ) {
			g.setColor( new Color( 0, 0, 0, 235 ) );
			g.fillRect( 0, 0, width, height );
		}
		// 가짜 오류창 : 화면이 하얗게 흐려지고 가운데에 창
		if ( error > 0 )
			paintError( g, width, height );
		// 글리치 : 화면을 가로 띠로 잘라 옆으로 밀고, 색 띠를 몇 개 그림
		if ( glitch > 0 ) {
			for ( int i = 0; i < 7; i++ ) {
				int y = random.nextInt( height ), h = 4 + random.nextInt( 30 );
				g.copyArea( 0, y, width, h, random.nextInt( 81 ) - 40, 0 );
			}
			for ( int i = 0; i < 3; i++ ) {
				g.setColor( ( i % 2 == 0 ) ? new Color( 255, 30, 60, 90 ) : new Color( 40, 240, 255, 70 ) );
				g.fillRect( 0, random.nextInt( height ), width, 2 + random.nextInt( 8 ) );
			}
		}
		// 빨간 번쩍임 : 처음이 가장 진하고 점점 사라짐
		if ( flash > 0 ) {
			g.setColor( new Color( 200, 0, 0, flash * 15 ) );
			g.fillRect( 0, 0, width, height );
		}
	}
	// 가짜 오류창 그리기 (게임 화면 안에 그리는 그림일 뿐, 실제 프로그램과는 상관없음)
	protected void paintError( Graphics g, int width, int height ) {
		g.setColor( new Color( 255, 255, 255, 70 ) );
		g.fillRect( 0, 0, width, height );
		int w = width * 36 / 100, h = height * 22 / 100, x = ( width - w ) / 2, y = ( height - h ) / 2;
		int font = height / 48;
		g.setColor( new Color( 236, 236, 236 ) );
		g.fillRect( x, y, w, h );
		g.setColor( new Color( 120, 120, 120 ) );
		g.drawRect( x, y, w, h );
		g.setColor( new Color( 250, 250, 250 ) );
		g.fillRect( x + 1, y + 1, w - 1, font * 2 );
		g.setColor( Color.black );
		g.setFont( new Font( "굴림", Font.PLAIN, font ) );
		g.drawString( "HorrorGame (응답 없음)", x + font, y + font * 3 / 2 );
		g.setFont( new Font( "굴림", Font.BOLD, font + 2 ) );
		g.drawString( "HorrorGame이(가) 응답하지 않습니다.", x + font * 2, y + font * 5 );
		g.setFont( new Font( "굴림", Font.PLAIN, font ) );
		g.drawString( "프로그램을 다시 시작하면 정보가 손실될 수 있습니다.", x + font * 2, y + font * 7 );
		// 버튼 두 개 (누를 수는 없음)
		int bw = font * 8, bh = font * 2, by = y + h - bh - font;
		for ( int i = 0; i < 2; i++ ) {
			int bx = x + w - ( bw + font ) * ( 2 - i );
			g.setColor( new Color( 225, 225, 225 ) );
			g.fillRect( bx, by, bw, bh );
			g.setColor( new Color( 150, 150, 150 ) );
			g.drawRect( bx, by, bw, bh );
			g.setColor( Color.black );
			g.drawString( ( i == 0 ) ? "프로그램 닫기" : "응답 대기", bx + font, by + font * 3 / 2 );
		}
	}
}
