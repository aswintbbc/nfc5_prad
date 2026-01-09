class NfcMailboxResult {
  final List<int> sent;
  final List<int> received;
  final int length;

  NfcMailboxResult({
    required this.sent,
    required this.received,
    required this.length,
  });

  factory NfcMailboxResult.fromMap(Map<String, dynamic> map) {
    return NfcMailboxResult(
      sent: List<int>.from(map['sent']),
      received: List<int>.from(map['received']),
      length: map['length'],
    );
  }

  @override
  String toString() {
    return 'Mailbox(length=$length, sent=$sent, received=$received)';
  }
}
