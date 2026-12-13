package org.ronininc.kingmaker.pixel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.provider.ContactsContract;
import android.widget.Toast;

/** No SEND_SMS, CALL_PHONE, or broad contact/inbox permission. */
final class LocalComms {
    static final int PICK_RECIPIENT = 47;
    private final Activity activity;
    private LocalCommsCommand pending;
    LocalComms(Activity activity) { this.activity = activity; }

    boolean accept(String words) {
        var command = LocalCommsCommand.parse(words);
        if (command == null) return false;
        String direct = LocalCommsCommand.addressFor(command.kind(),command.recipient());
        if (direct != null) open(command, direct);
        else pick(command);
        return true;
    }

    private void pick(LocalCommsCommand command) {
        new AlertDialog.Builder(activity)
                .setTitle("Choose contact for " + command.recipient())
                .setMessage("Ronin can use only the number or email you select. Nothing is sent or dialed automatically.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Choose", (d,w) -> {
                    var intent = new Intent(Intent.ACTION_PICK).setType(command.kind() == LocalCommsCommand.Kind.EMAIL
                        ? ContactsContract.CommonDataKinds.Email.CONTENT_TYPE
                        : ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE);
                    pending = command;
                    try { activity.startActivityForResult(intent, PICK_RECIPIENT); }
                    catch (ActivityNotFoundException | SecurityException ignored) {
                        pending = null; toast("No contacts picker is available");
                    }
                }).show();
    }

    void selected(int resultCode, Intent result) {
        var command = pending;
        pending = null;
        if (command == null || resultCode != Activity.RESULT_OK || result == null) return;
        Uri uri = result.getData();
        if (uri == null || !"content".equals(uri.getScheme()) || !ContactsContract.AUTHORITY.equals(uri.getAuthority())) {
            toast("Choose a contact from Android Contacts"); return;
        }
        // The picker grants access to one result URI, not the full contacts store.
        String column = command.kind() == LocalCommsCommand.Kind.EMAIL
                ? ContactsContract.CommonDataKinds.Email.ADDRESS : ContactsContract.CommonDataKinds.Phone.NUMBER;
        String recipient = null;
        try (var cursor = activity.getContentResolver().query(uri, new String[]{column}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) recipient = LocalCommsCommand.addressFor(command.kind(),cursor.getString(0));
        } catch (RuntimeException ignored) {}
        if (recipient == null) toast("That contact has no supported number or email");
        else open(command,recipient);
    }

    private void open(LocalCommsCommand command,String recipient) {
        Intent intent;
        if (command.kind() == LocalCommsCommand.Kind.DIAL) {
            intent = new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel",recipient,null));
        } else if (command.kind() == LocalCommsCommand.Kind.SMS) {
            intent = new Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto",recipient,null));
            intent.putExtra("sms_body",command.body());
        } else {
            // ACTION_SENDTO with mailto constrains the intent to email composers.
            intent = new Intent(Intent.ACTION_SENDTO,
                    Uri.parse("mailto:" + Uri.encode(recipient,"@") + "?body=" + Uri.encode(command.body())));
        }
        try { activity.startActivity(intent); }
        catch (ActivityNotFoundException | SecurityException ignored) { toast("No app can open that draft"); }
    }

    private void toast(String msg) { Toast.makeText(activity,msg,Toast.LENGTH_LONG).show(); }
}
