import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import move.TopViewObject;
// 호러 게임 캐릭터 : 탑 뷰 캐릭터에 이벤트 칸, 맵 교체, 시야 제한, 배경 그림, 4방향 캐릭터를 추가
public class HorrorObject extends TopViewObject
{
	protected int[][] event;           // 이벤트 번호 배열 (0이면 이벤트 없음)
	protected int scope = 0;           // 시야 칸 수 (0이면 전체가 보임)
	protected Image background = null; // 맵 전체 배경 그림 (없으면 타일로 그림)
	protected Image[] player;          // 캐릭터 그림 : 0 아래, 1 위, 2 왼쪽, 3 오른쪽
	protected Image light;             // 손전등 불빛 (가운데만 뚫린 검은 그림)
	protected int facing = 0;          // 캐릭터가 보는 방향 (player 배열 번호)
	protected boolean investigate = false;  // 조사 키(스페이스, 엔터)를 눌렀는지
	protected boolean showTiles = true;     // 배경 위에 바뀐 칸(셔터, 413호 문) 타일을 그릴지
	protected String backgroundFile = "";   // 지금 배경 그림 파일 이름
	protected final String imagePath;
	public static final int PLAYER_W = 32, PLAYER_H = 64;   // 화면에 그리는 캐릭터 크기 (그림은 48 x 96)
	public static final int STEP_FRAMES = 6;                // 한 칸 걷는 데 걸리는 프레임 (6 x 0.025초 = 0.15초, 숫자가 클수록 느림)
	public static final int SLIDE = ( IMGSIZE + STEP_FRAMES - 1 ) / STEP_FRAMES;   // 한 프레임에 미끄러지는 픽셀 (40 / 6 → 7)
	protected int drawX, drawY;   // 화면에 그리는 위치(픽셀) : 칸 위치를 따라 조금씩 따라감
	protected int bob = 0;        // 걸을 때 몸이 들썩이는 높이(픽셀)
	protected int dim = 0;        // 남은 프레임 동안 손전등 불빛이 반으로 좁아짐
	protected int tapX = 0, tapY = 0;   // 짧게 톡 누른 방향 (게임 진행 전에 키를 떼도 한 칸은 걷게)

	public HorrorObject( int[][] map, int[][] event, int x, int y, final String imagePath ) {
		super( map, x, y, imagePath );
		this.event = event;
		this.imagePath = imagePath;
		// 맵 그림 번호 순서대로 이미지 준비 (0 바닥, 1 벽, 2 캐릭터는 원본과 같은 번호)
		final String[] tiles = { "floor.png", "wall.png", "character.png", "desk.png", "door.png", "stairs.png",
		                         "locker.png", "board.png", "window.png", "blackboard.png", "projector.png",
		                         "water.png", "sofa.png", "game.png", "poster.png", "elevator.png",
		                         "shutter.png", "chair.png", "clock.png", "box.png", "door413.png" };
		this.image = new Image[tiles.length];
		for ( int i = 0; i < tiles.length; i++ )
			this.image[i] = new ImageIcon( imagePath + tiles[i] ).getImage();
		// 4방향 캐릭터 그림 (가로 48 x 세로 96)
		final String[] players = { "player_down.png", "player_up.png", "player_left.png", "player_right.png" };
		this.player = new Image[players.length];
		for ( int i = 0; i < players.length; i++ )
			this.player[i] = new ImageIcon( imagePath + players[i] ).getImage();
		this.light = new ImageIcon( imagePath + "light.png" ).getImage();
		this.drawX = this.x * IMGSIZE;
		this.drawY = this.y * IMGSIZE;
	}
	// 걷는 모습 : 그리는 위치를 실제 칸 쪽으로 SLIDE 픽셀씩 옮기고, 칸 사이 가운데쯤에서 몸을 들썩임
	public void animate() {
		int targetX = this.x * IMGSIZE, targetY = this.y * IMGSIZE;
		// 한 칸보다 멀면(맵 이동, 다시 시작) 바로 그 칸으로
		if ( ( Math.abs( targetX - drawX ) > IMGSIZE ) || ( Math.abs( targetY - drawY ) > IMGSIZE ) ) {
			drawX = targetX;
			drawY = targetY;
		}
		if ( drawX < targetX ) drawX = Math.min( drawX + SLIDE, targetX );
		if ( drawX > targetX ) drawX = Math.max( drawX - SLIDE, targetX );
		if ( drawY < targetY ) drawY = Math.min( drawY + SLIDE, targetY );
		if ( drawY > targetY ) drawY = Math.max( drawY - SLIDE, targetY );
		// 칸 사이 가운데쯤(남은 거리 1/3 ~ 2/3)이면 3픽셀, 나머지 걷는 중엔 2픽셀, 멈추면 0 (한 칸에 한 번 통통)
		int left = Math.abs( targetX - drawX ) + Math.abs( targetY - drawY );
		bob = ( left == 0 ) ? 0 : ( ( ( left > IMGSIZE / 3 ) && ( left < IMGSIZE * 2 / 3 ) ) ? 3 : 2 );
		if ( dim > 0 )
			dim--;
	}
	public void dim( int frames ) { this.dim = frames; }
	// 그 칸이 지나갈 수 있는 바닥인지 (맵 밖이면 false)
	public boolean isFloor( int x, int y ) {
		if ( ( x < 0 ) || ( y < 0 ) || ( x >= map[0].length ) || ( y >= map.length ) )
			return false;
		return passable( map[y][x] );
	}
	public int drawX() { return this.drawX; }
	public int drawY() { return this.drawY - this.bob; }
	// 지나갈 수 있는 그림 번호 : 0 바닥, 4 문, 5 계단, 20 413호 문 (나머지 가구·벽 장식은 벽처럼 막힘)
	protected boolean passable( int tile ) {
		return ( tile == 0 ) || ( tile == 4 ) || ( tile == 5 ) || ( tile == 20 );
	}
	// 이동(Override) : 누른 방향을 바라보고, 맵 밖이거나 지나갈 수 없는 칸이면 이동하지 않음
	@Override
	public void move( int directionX, int directionY ) {
		if ( directionY == DOWN )  facing = 0;
		if ( directionY == UP )    facing = 1;
		if ( directionX == LEFT )  facing = 2;
		if ( directionX == RIGHT ) facing = 3;
		int nextX = x + directionX, nextY = y + directionY;
		if ( ( nextX < 0 ) || ( nextY < 0 ) || ( nextX >= map[0].length ) || ( nextY >= map.length ) )
			return;
		if ( passable( map[nextY][nextX] ) )
			super.move( directionX, directionY );
	}
	// 키를 누르면(Override) : 스페이스·엔터는 조사, ESC는 무시(일시정지 메뉴), 나머지는 원래대로 이동 방향 설정
	@Override
	public void keyPressed( KeyEvent e ) {
		if ( ( e.getKeyCode() == KeyEvent.VK_SPACE ) || ( e.getKeyCode() == KeyEvent.VK_ENTER ) )
			investigate = true;
		else if ( e.getKeyCode() == KeyEvent.VK_ESCAPE )
			return;   // 원본(ObjectByKey)은 ESC로 바로 종료하지만, 여기서는 일시정지 메뉴(HorrorPanel)가 처리
		else {
			super.keyPressed( e );
			tapX = directionX;
			tapY = directionY;
		}
	}
	// 이동(Override) : 키를 누르고 있으면 그 방향, 이미 뗐으면 짧게 누른 방향으로 한 칸
	@Override
	public void move() {
		int dx = directionX, dy = directionY;
		if ( ( dx == STOP ) && ( dy == STOP ) ) {
			dx = tapX;
			dy = tapY;
		}
		tapX = STOP;
		tapY = STOP;
		if ( ( dx != STOP ) || ( dy != STOP ) )
			move( dx, dy );
	}
	// 조사 키를 눌렀는지 한 번만 확인 (확인하면 다시 false)
	public boolean takeInvestigate() {
		boolean pressed = investigate;
		investigate = false;
		return pressed;
	}
	// 지금 서 있는 칸의 이벤트 번호
	public int eventHere() {
		return event[this.y][this.x];
	}
	// 바라보는 앞 칸의 이벤트 번호 (맵 밖이면 0)
	public int eventAhead() {
		int[] dx = { 0, 0, -1, 1 }, dy = { 1, -1, 0, 0 };   // 아래, 위, 왼쪽, 오른쪽
		int ax = x + dx[facing], ay = y + dy[facing];
		if ( ( ax < 0 ) || ( ay < 0 ) || ( ax >= map[0].length ) || ( ay >= map.length ) )
			return 0;
		return event[ay][ax];
	}
	// 이동 멈추기 (카드로 넘어갈 때 미끄러짐 방지)
	public void stop() {
		this.directionX = STOP;
		this.directionY = STOP;
		this.tapX = STOP;
		this.tapY = STOP;
		this.investigate = false;
	}
	// 다른 맵으로 교체
	public void changeMap( int[][] map, int[][] event, int x, int y, int scope ) {
		this.map = map;
		this.event = event;
		this.x = x;
		this.y = y;
		this.scope = scope;
		this.maxX = map[0].length - 1;
		this.maxY = map.length - 1;
		this.drawX = x * IMGSIZE;
		this.drawY = y * IMGSIZE;
	}
	// 배경 그림 바꾸기 (빈 글자 ""이면 배경 없이 타일로 그림, 같은 그림이면 다시 읽지 않음)
	public void setBackground( String file, boolean showTiles ) {
		this.showTiles = showTiles;
		if ( file.equals( backgroundFile ) )
			return;
		backgroundFile = file;
		if ( file.equals( "" ) )
			this.background = null;
		else
			this.background = new ImageIcon( imagePath + file ).getImage();
	}
	// 그림 파일이 image 폴더에 있는지 (없으면 그림 너비가 -1)
	public boolean hasImage( String file ) {
		return new ImageIcon( imagePath + file ).getIconWidth() > 0;
	}
	public void setScope( int scope ) {
		this.scope = scope;
	}
	public int x() { return this.x; }
	public int y() { return this.y; }

	// 화면 출력(Override) : 배경(또는 타일) → 캐릭터 → 어두운 맵이면 시야 밖을 검게
	@Override
	public void paint( Graphics g ) {
		// 1. 배경 그림이 있으면 맵 크기에 맞게 한 장으로 그리기
		if ( background != null )
			g.drawImage( background, 0, 0, backgroundWidth(), backgroundHeight(), null );
		// 2. 칸마다 그리기 : 배경이 없으면 모든 타일, 배경이 있으면 진행에 따라 바뀌는 칸(16 셔터, 20 413호 문)만
		//    (바뀐 모습이 그려진 배경을 쓰는 중이면 타일은 그리지 않음)
		for ( int y = 0; y < map.length; y++ ) {
			for ( int x = 0; x < map[0].length; x++ ) {
				int index = map[y][x];
				if ( ( background == null ) || ( showTiles && ( ( index == 16 ) || ( index == 20 ) ) ) )
					g.drawImage( image[index], x*IMGSIZE, y*IMGSIZE, IMGSIZE, IMGSIZE, null );
			}
		}
		// 3. 캐릭터 : 가로 32 x 세로 64 (칸 가운데에, 발이 칸 바닥에 닿도록, 걷는 중이면 칸 사이 위치에)
		g.drawImage( player[facing], drawX + ( IMGSIZE - PLAYER_W ) / 2, drawY() + IMGSIZE - PLAYER_H, PLAYER_W, PLAYER_H, null );
		// 4. 어두운 맵 : 캐릭터 둘레만 동그랗게 보이도록 불빛 그림 덮기 (시야 2칸 기준, 넓어지면 그만큼 확대)
		if ( scope > 0 ) {
			int w = light.getWidth( null ) * scope / 2, h = light.getHeight( null ) * scope / 2;
			if ( dim > 0 ) {   // 불빛이 좁아진 동안은 반 크기
				w = w / 2;
				h = h / 2;
			}
			int lx = drawX + IMGSIZE/2 - w/2, ly = drawY - h/2;
			g.drawImage( light, lx, ly, w, h, null );
			// 불빛 그림이 덮지 못한 바깥도 검게
			int mapW = backgroundWidth(), mapH = backgroundHeight();
			g.setColor( new Color( 4, 4, 10, 246 ) );
			g.fillRect( 0, 0, mapW, Math.max( ly, 0 ) );
			g.fillRect( 0, ly + h, mapW, Math.max( mapH - ly - h, 0 ) );
			g.fillRect( 0, ly, Math.max( lx, 0 ), h );
			g.fillRect( lx + w, ly, Math.max( mapW - lx - w, 0 ), h );
		}
	}
}
