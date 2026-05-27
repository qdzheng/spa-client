/*
 *****************************************************************************
 *
 * File:    fwknop_client.c
 *
 * Purpose: An implementation of an fwknop client JNI interface for Android.
 *
 *  Fwknop is developed primarily by the people listed in the file 'AUTHORS'.
 *  Copyright (C) 2009-2014 fwknop developers and contributors. For a full
 *  list of contributors, see the file 'CREDITS'.
 *
 *  License (GNU General Public License):
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program; if not, write to the Free Software
 *     Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307
 *     USA
 *
 * ****************************************************************************
 */
#include <jni.h>
#include "fwknop_client.h"
#include "fko.h"

/* Format error message.
 */
static char *
fko_errmsg(char *msg, int res) {
    static char err_msg[MSG_BUFSIZE + 1] = {0};
    snprintf(err_msg, MSG_BUFSIZE, "Error: %s: %s", msg, fko_errstr(res));
    return (err_msg);
}

JNIEXPORT jstring JNICALL
Java_com_zane_fwknopclient_spa_SpaGenerator_generateSpaPacketNative(
    JNIEnv* env, jobject thiz,
    jstring jallowip, jstring jaccess, jstring jpasswd, jboolean jpasswd_b64,
    jstring jhmac, jboolean jhmac_b64, jstring jdigest_type, jstring jhmac_type,
    jint jfw_timeout, jstring jnat_access, jboolean jnat_local, jstring jserver_cmd,
    jboolean jlegacy
) {
    fko_ctx_t ctx = NULL;
    int res;
    short message_type;
    short digest_type = FKO_DIGEST_SHA256;
    short hmac_type = FKO_HMAC_SHA256;
    int key_len = 0, hmac_str_len = 0;
    char res_msg[MSG_BUFSIZE + 1] = {0};
    char spa_msg[MSG_BUFSIZE + 1] = {0};
    jstring ourSpa = NULL;

    char passwd_str[MAX_KEY_LEN + 1] = {0};
    char hmac_str[MAX_KEY_LEN + 1] = {0};
    char *spa_data_ptr = NULL;

    LOGV("**** Init fwknop SPA generation ****");

    /* Convert parameters from JNI to C strings */
    const char *allowip_str = jallowip ? (*env)->GetStringUTFChars(env, jallowip, 0) : NULL;
    const char *access_str = jaccess ? (*env)->GetStringUTFChars(env, jaccess, 0) : NULL;
    const char *passwd_raw = jpasswd ? (*env)->GetStringUTFChars(env, jpasswd, 0) : NULL;
    const char *hmac_raw = jhmac ? (*env)->GetStringUTFChars(env, jhmac, 0) : NULL;
    const char *set_digest_type = jdigest_type ? (*env)->GetStringUTFChars(env, jdigest_type, 0) : NULL;
    const char *set_hmac_type = jhmac_type ? (*env)->GetStringUTFChars(env, jhmac_type, 0) : NULL;
    const char *nat_access_str = jnat_access ? (*env)->GetStringUTFChars(env, jnat_access, 0) : NULL;
    const char *server_cmd_str = jserver_cmd ? (*env)->GetStringUTFChars(env, jserver_cmd, 0) : NULL;

    LOGV("JNI parameters: allowip='%s', access='%s', server_cmd='%s'", 
         allowip_str ? allowip_str : "NULL",
         access_str ? access_str : "NULL",
         server_cmd_str ? server_cmd_str : "NULL");

    /* Sanity checks */
    if (access_str == NULL && (server_cmd_str == NULL || server_cmd_str[0] == 0x0)) {
        sprintf(res_msg, "Error: Invalid or missing access string");
        goto cleanup;
    }
    if (allowip_str == NULL) {
        sprintf(res_msg, "Error: Invalid or missing allow IP");
        goto cleanup;
    }
    if (passwd_raw == NULL) {
        sprintf(res_msg, "Error: Invalid or missing password");
        goto cleanup;
    }

    /* Key decoding / setup */
    if (jpasswd_b64) {
        key_len = fko_base64_decode(passwd_raw, (unsigned char *)passwd_str);
        if (key_len > MAX_KEY_LEN || key_len < 0) {
            sprintf(res_msg, "Error: Invalid base64 key length: %d", key_len);
            goto cleanup;
        }
    } else {
        key_len = strlen(passwd_raw);
        if (key_len > MAX_KEY_LEN) {
            key_len = MAX_KEY_LEN;
        }
        memcpy(passwd_str, passwd_raw, key_len);
    }

    /* HMAC key decoding / setup */
    if (hmac_raw != NULL && hmac_raw[0] != 0x0) {
        if (jhmac_b64) {
            hmac_str_len = fko_base64_decode(hmac_raw, (unsigned char *)hmac_str);
            if (hmac_str_len > MAX_KEY_LEN || hmac_str_len < 0) {
                sprintf(res_msg, "Error: Invalid base64 hmac key length: %d", hmac_str_len);
                goto cleanup;
            }
        } else {
            hmac_str_len = strlen(hmac_raw);
            if (hmac_str_len > MAX_KEY_LEN) {
                hmac_str_len = MAX_KEY_LEN;
            }
            memcpy(hmac_str, hmac_raw, hmac_str_len);
        }
    }

    /* Set message type */
    if (server_cmd_str != NULL && server_cmd_str[0] != 0x0) {
        message_type = FKO_COMMAND_MSG;
    } else {
        message_type = FKO_CLIENT_TIMEOUT_NAT_ACCESS_MSG;
    }

    /* Initialize context */
    res = fko_new(&ctx);
    if (res != FKO_SUCCESS) {
        strcpy(res_msg, fko_errmsg("Unable to create FKO context", res));
        goto cleanup;
    }

    /* Configure SPA message payload */
    if (message_type == FKO_COMMAND_MSG) {
        fko_set_spa_message_type(ctx, message_type);
        res = fko_set_spa_message(ctx, server_cmd_str);
        if (res != FKO_SUCCESS) {
            strcpy(res_msg, fko_errmsg("Error setting SPA command message", res));
            goto cleanup;
        }
    } else {
        res = fko_set_spa_client_timeout(ctx, jfw_timeout);
        if (res != FKO_SUCCESS) {
            strcpy(res_msg, fko_errmsg("Error setting FW timeout", res));
            goto cleanup;
        }

        snprintf(spa_msg, MSG_BUFSIZE, "%s,%s", allowip_str, access_str);
        res = fko_set_spa_message(ctx, spa_msg);
        if (res != FKO_SUCCESS) {
            strcpy(res_msg, fko_errmsg("Error setting SPA access message", res));
            goto cleanup;
        }
    }

    /* Legacy Mode IV setup if required */
    if (jlegacy) {
        res = fko_set_spa_encryption_mode(ctx, FKO_ENC_MODE_CBC_LEGACY_IV);
        if (res != FKO_SUCCESS) {
            strcpy(res_msg, fko_errmsg("Error setting legacy IV mode", res));
            goto cleanup;
        }
        if (key_len > 16) {
            key_len = 16;
        }
    }

    /* Set HMAC type if HMAC key provided */
    if (hmac_str_len > 0) {
        if (set_hmac_type != NULL) {
            if (strcmp(set_hmac_type, "MD5") == 0) {
                hmac_type = FKO_HMAC_MD5;
            } else if (strcmp(set_hmac_type, "SHA1") == 0) {
                hmac_type = FKO_HMAC_SHA1;
            } else if (strcmp(set_hmac_type, "SHA256") == 0) {
                hmac_type = FKO_HMAC_SHA256;
            } else if (strcmp(set_hmac_type, "SHA384") == 0) {
                hmac_type = FKO_HMAC_SHA384;
            } else if (strcmp(set_hmac_type, "SHA512") == 0) {
                hmac_type = FKO_HMAC_SHA512;
            }
        }
        res = fko_set_spa_hmac_type(ctx, hmac_type);
        if (res != FKO_SUCCESS) {
            strcpy(res_msg, fko_errmsg("Error setting SPA HMAC type", res));
            goto cleanup;
        }
    }

    /* Set NAT options if specified */
    if (nat_access_str != NULL && nat_access_str[0] != 0x0) {
        if (jnat_local) {
            message_type = FKO_CLIENT_TIMEOUT_LOCAL_NAT_ACCESS_MSG;
            fko_set_spa_message_type(ctx, message_type);
        }
        res = fko_set_spa_nat_access(ctx, nat_access_str);
        if (res != FKO_SUCCESS) {
            strcpy(res_msg, fko_errmsg("Error setting NAT string", res));
            goto cleanup;
        }
    }

    /* Set digest type */
    if (set_digest_type != NULL) {
        if (strcmp(set_digest_type, "MD5") == 0) {
            digest_type = FKO_DIGEST_MD5;
        } else if (strcmp(set_digest_type, "SHA1") == 0) {
            digest_type = FKO_DIGEST_SHA1;
        } else if (strcmp(set_digest_type, "SHA256") == 0) {
            digest_type = FKO_DIGEST_SHA256;
        } else if (strcmp(set_digest_type, "SHA384") == 0) {
            digest_type = FKO_DIGEST_SHA384;
        } else if (strcmp(set_digest_type, "SHA512") == 0) {
            digest_type = FKO_DIGEST_SHA512;
        }
    }
    res = fko_set_spa_digest_type(ctx, digest_type);
    if (res != FKO_SUCCESS) {
        strcpy(res_msg, fko_errmsg("Error setting SPA digest type", res));
        goto cleanup;
    }

    /* Finalize Context (Encrypts and generates HMAC) */
    res = fko_spa_data_final(ctx, passwd_str, key_len, hmac_str, hmac_str_len);
    if (res != FKO_SUCCESS) {
        strcpy(res_msg, fko_errmsg("Error finalizing SPA packet data", res));
        goto cleanup;
    }

    /* Fetch raw SPA packet payload */
    res = fko_get_spa_data(ctx, &spa_data_ptr);
    if (res != FKO_SUCCESS || spa_data_ptr == NULL) {
        strcpy(res_msg, fko_errmsg("Error fetching generated SPA payload", res));
        goto cleanup;
    }

cleanup:
    /* Clean up native JNI local string resources */
    if (jallowip && allowip_str) (*env)->ReleaseStringUTFChars(env, jallowip, allowip_str);
    if (jaccess && access_str) (*env)->ReleaseStringUTFChars(env, jaccess, access_str);
    if (jpasswd && passwd_raw) (*env)->ReleaseStringUTFChars(env, jpasswd, passwd_raw);
    if (jhmac && hmac_raw) (*env)->ReleaseStringUTFChars(env, jhmac, hmac_raw);
    if (jdigest_type && set_digest_type) (*env)->ReleaseStringUTFChars(env, jdigest_type, set_digest_type);
    if (jhmac_type && set_hmac_type) (*env)->ReleaseStringUTFChars(env, jhmac_type, set_hmac_type);
    if (jnat_access && nat_access_str) (*env)->ReleaseStringUTFChars(env, jnat_access, nat_access_str);
    if (jserver_cmd && server_cmd_str) (*env)->ReleaseStringUTFChars(env, jserver_cmd, server_cmd_str);

    /* Construct return value */
    if (res_msg[0] != 0x0) {
        ourSpa = (*env)->NewStringUTF(env, res_msg);
    } else if (spa_data_ptr != NULL) {
        ourSpa = (*env)->NewStringUTF(env, spa_data_ptr);
    } else {
        ourSpa = (*env)->NewStringUTF(env, "Error: Unknown encryption error");
    }

    /* Destroy context and free resources */
    if (ctx != NULL) {
        fko_destroy(ctx);
    }

    return ourSpa;
}
