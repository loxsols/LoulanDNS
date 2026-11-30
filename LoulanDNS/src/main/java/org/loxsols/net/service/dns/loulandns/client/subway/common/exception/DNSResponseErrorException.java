package org.loxsols.net.service.dns.loulandns.client.subway.common.exception;

import org.loxsols.net.service.dns.loulandns.client.common.DNSClientCommonException;
import org.loxsols.net.service.dns.loulandns.client.subway.common.DNSSubwayCommonException;
import org.loxsols.net.service.dns.loulandns.server.common.DNSServiceCommonException;
import org.loxsols.net.service.dns.loulandns.server.common.util.LoulanDNSProtocolUtils;
import org.loxsols.net.service.dns.loulandns.server.common.util.LoulanDNSUtils;
import org.loxsols.net.service.dns.loulandns.server.logical.model.protocol.dns.message.IDNSResponseMessage;

/**
 * IPアドレス空間のサブネット表記(CIDR形式 : Ex."128.0.0.0/8")に適合しない場合の例外.
 * 
 * InvalidIPSubnetFormatException
 */

/**
 * DNSレスポンスがError(NXDOMAIN, NODMAIN, ...etc)などの場合の例外
 * 
 * DNSResponseErrorException
 */
public class DNSResponseErrorException extends DNSSubwayCommonException
{

    IDNSResponseMessage dnsResponseMessage;

    public void setDNSResponseMesage(IDNSResponseMessage value)
    {
        this.dnsResponseMessage = value;
    }

    public IDNSResponseMessage getDNSResponseMessage()
    {
        return this.dnsResponseMessage;
    }

    public long getDNSResponseCode() throws DNSServiceCommonException
    {
        if ( getDNSResponseMessage() == null )
        {
            String msg = String.format("Failed to get DNSResponseCode, DNSResponseMessage is null.");
            DNSServiceCommonException exception = new DNSServiceCommonException(msg);
            throw exception;
        }

        if ( getDNSResponseMessage().getDNSHeaderSection() == null )
        {
            String msg = String.format("Failed to get DNSResponseCode, HeaderSection is null.");
            DNSServiceCommonException exception = new DNSServiceCommonException(msg);
            throw exception;
        }

        long rcode = getDNSResponseMessage().getDNSHeaderSection().getRCode();

        return rcode;
    }

    public String getDNSResponseCodeString() throws DNSServiceCommonException
    {
        if ( getDNSResponseMessage() == null )
        {
            String msg = String.format("Failed to get DNSResponseCode, DNSResponseMessage is null.");
            DNSServiceCommonException exception = new DNSServiceCommonException(msg);
            throw exception;
        }

        if ( getDNSResponseMessage().getDNSHeaderSection() == null )
        {
            String msg = String.format("Failed to get DNSResponseCode, HeaderSection is null.");
            DNSServiceCommonException exception = new DNSServiceCommonException(msg);
            throw exception;
        }

        String rcodeString = getDNSResponseMessage().getDNSHeaderSection().getRCodeString();

        return rcodeString;
    }


    public DNSResponseErrorException(String msg, Throwable cause, IDNSResponseMessage dnsResponseMessage)
    {
        super(msg, cause);
        setDNSResponseMesage(dnsResponseMessage);
    }

    public DNSResponseErrorException(String msg, IDNSResponseMessage dnsResponseMessage)
    {
        super(msg);
        setDNSResponseMesage(dnsResponseMessage);
    }

}