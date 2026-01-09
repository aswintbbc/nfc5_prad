import 'dart:async';
import 'package:flutter/services.dart';
import 'package:nfc5_prad/nfc_mailbox_result.dart';

class NfcMailboxService {
  static const MethodChannel _channel = MethodChannel('nfc_v_channel');

  final StreamController<NfcMailboxResult> _mailboxController =
      StreamController.broadcast();

  final StreamController<String> _errorController =
      StreamController.broadcast();

  NfcMailboxService._internal() {
    _channel.setMethodCallHandler(_handleMethodCall);
  }

  static final NfcMailboxService instance = NfcMailboxService._internal();

  // ---------------- STREAMS ----------------

  Stream<NfcMailboxResult> get mailboxStream => _mailboxController.stream;

  Stream<String> get errorStream => _errorController.stream;

  // ---------------- METHOD HANDLER ----------------

  Future<void> _handleMethodCall(MethodCall call) async {
    switch (call.method) {
      case 'onMailboxResult':
        final result = NfcMailboxResult.fromMap(
          Map<String, dynamic>.from(call.arguments),
        );
        _mailboxController.add(result);
        break;

      case 'onNfcError':
        _errorController.add(call.arguments?.toString() ?? 'Unknown error');
        break;

      default:
        break;
    }
  }

  // ---------------- CLEANUP ----------------

  void dispose() {
    _mailboxController.close();
    _errorController.close();
  }
}
