import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
// 질문 패널 클래스 (1405 열쇠찾기 QuestionPanel 수정)
public class QuestionPanel extends JPanel
{
	private JRadioButton option1, option2;
	private String result1, result2;
	// 질문 패널 초기화 : 번호, 질문, 항목1, 항목1 결과, 항목2, 항목2 결과, (그림 파일)
	public QuestionPanel( Container frame, CardLayout cards, String[] question ) {
		// 전체화면용 꾸미기 : 바깥은 BorderLayout, 가장자리 4곳에 빈 칸을 넣어 여백을 만들고
		// 가운데 패널(GridLayout)에 그림, 질문, 항목을 차례로 넣음
		setLayout( new BorderLayout() );
		setBackground( Color.black );
		add( space( 200, 60 ), BorderLayout.NORTH );
		add( space( 200, 60 ), BorderLayout.SOUTH );
		add( space( 200, 60 ), BorderLayout.WEST );
		add( space( 200, 60 ), BorderLayout.EAST );
		JPanel center = new JPanel( new GridLayout( 0, 1 ) );
		center.setBackground( Color.black );
		add( center, BorderLayout.CENTER );
		// 장면 그림이 있으면 맨 위에 제시 (리모컨 TV 예제의 ImageIcon 방식)
		if( ( question.length > 6 ) && !question[6].equals("") ) {
			ImageIcon icon = new ImageIcon( new ImageIcon( "image/" + question[6] ).getImage().getScaledInstance( 480, 240, Image.SCALE_REPLICATE ) );
			center.add( new JLabel( icon ) );
		}
		// 질문 제시 : 즉사 카드는 빨간 글씨
		JLabel label = new JLabel( toHtml( question[1] ) );
		label.setFont( new Font( "굴림", Font.BOLD, 28 ) );
		label.setForeground( question[0].contains( "dead-" ) ? new Color( 220, 40, 40 ) : Color.white );
		if ( question[1].contains( "<center>" ) )   // 크레딧처럼 가운데 정렬한 카드
			label.setHorizontalAlignment( JLabel.CENTER );
		center.add( label );
		// 항목1 제시 : 선택시 반응할 리스너 등록
		ClickListener click = new ClickListener();
		if( ( question.length > 3 ) && !question[2].equals("") ) {
			option1 = makeOption( center, question[2], click );
			result1 = question[3];
		}
		// 항목2 제시 : 선택시 반응할 리스너 등록
		if( ( question.length > 5 ) && !question[4].equals("") ) {
			option2 = makeOption( center, question[4], click );
			result2 = question[5];
		}
	}
	// 여백용 빈 칸 (크기만 있는 JLabel)
	private JLabel space( int width, int height ) {
		JLabel blank = new JLabel();
		blank.setPreferredSize( new Dimension( width, height ) );
		return blank;
	}
	// 선택 항목 만들기
	private JRadioButton makeOption( JPanel center, String text, ClickListener click ) {
		JRadioButton option = new JRadioButton( text );
		option.setFont( new Font( "굴림", Font.BOLD, 26 ) );
		option.setBackground( Color.black );
		option.setForeground( new Color( 220, 220, 230 ) );
		option.addActionListener( click );
		center.add( option );
		return option;
	}
	// 질문 글자를 html로 : 줄바꿈(\n)은 <br>로 (이미 <html>로 시작하면 그대로)
	private String toHtml( String text ) {
		if ( text.contains( "<html>" ) )
			return text;
		text = text.replace( "&", "&amp;" ).replace( "<", "&lt;" ).replace( ">", "&gt;" );
		return "<html>" + text.replace( "\n", "<br>" ) + "</html>";
	}
	// 항목 선택시 결과에 따라 이동
	private class ClickListener implements ActionListener {
		@Override
		public void actionPerformed( ActionEvent event ) {
			if ( event.getSource() == option1 ) {
				option1.setSelected( false );
				GameState.go( result1 );
			}
			else if ( event.getSource() == option2 ) {
				option2.setSelected( false );
				GameState.go( result2 );
			}
		}
	}
}
