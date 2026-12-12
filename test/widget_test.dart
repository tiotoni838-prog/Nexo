import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:nexo_red/main.dart';

void main() {
  testWidgets('shows the NEXO RED starter interface', (tester) async {
    SharedPreferences.setMockInitialValues({});
    await tester.pumpWidget(const NexoRedApp());
    await tester.pumpAndSettle();

    expect(find.text('NEXO RED'), findsOneWidget);
    expect(find.text('Tus conversaciones'), findsOneWidget);
  });
}
